// Oxlint にない規則。.oxlintrc.json の jsPlugins が読む。React の state についての規則は lint-rules-state.ts に書く
import type { RuleTester } from "oxlint/plugins-dev";

/** 規則。Oxlint は型を公開していないので、公開している RuleTester から取り出す。 */
export type CreateRule = Exclude<Parameters<RuleTester["run"]>[1], { createOnce: unknown }>;
type Context = Parameters<CreateRule["create"]>[0];
type Comment = ReturnType<Context["sourceCode"]["getAllComments"]>[number];
/** 変数の有効な範囲。 */
export type Scope = ReturnType<Context["sourceCode"]["getScope"]>;
/** 構文木の節。 */
export type Node = Scope["block"];

function isDocumentation(comment: Comment): boolean {
  return comment.type === "Block" && /^\*[\s*]*[^\s*]/u.test(comment.value);
}

const comments: CreateRule = {
  create: (context) => ({
    Program(): void {
      for (const comment of context.sourceCode.getAllComments()) {
        if (!isDocumentation(comment)) {
          context.report({
            loc: comment.loc,
            message: "コメントは /** … */ の説明だけにする。それ以外は、名前や関数の分け方で伝える",
          });
        }
      }
    },
  }),
};

const DIRECT_EXPORT = "まとめて公開や再公開をせず、宣言に export を付け、使う側が元のファイルから import する";

const exports: CreateRule = {
  create: (context) => ({
    ExportAllDeclaration(node): void {
      context.report({ node, message: DIRECT_EXPORT });
    },
    ExportNamedDeclaration(node): void {
      if (node.declaration === null) {
        context.report({ node, message: DIRECT_EXPORT });
        return;
      }
      const documented = context.sourceCode.getCommentsBefore(node).some((comment) => isDocumentation(comment));
      if (!documented) {
        context.report({
          node,
          message: "公開するものには /** … */ の説明を付ける。制約や単位など、名前と型から分からないことを書く",
        });
      }
    },
  }),
};

// ミューテーションテスト（Stryker）は as の中を読み飛ばすので、処理があってもテストの不足に気づけない
const assertions: CreateRule = {
  create: (context) => {
    let depth = 0;
    const reportInside = (node: Node): void => {
      if (depth > 0) {
        context.report({
          node,
          message:
            "as の中に処理を書かない。ミューテーションテストが読み飛ばす。satisfies か型注釈を使うか、処理を外に出す",
        });
      }
    };
    return {
      TSAsExpression(): void {
        depth += 1;
      },
      "TSAsExpression:exit"(): void {
        depth -= 1;
      },
      ArrowFunctionExpression: reportInside,
      BinaryExpression: reportInside,
      CallExpression: reportInside,
      ChainExpression: reportInside,
      ConditionalExpression: reportInside,
      FunctionExpression: reportInside,
      LogicalExpression: reportInside,
      NewExpression: reportInside,
      TemplateLiteral(node): void {
        if (node.expressions.length > 0) {
          reportInside(node);
        }
      },
      UnaryExpression(node): void {
        // -1 のような負の数は、処理ではなくただの値
        if (node.operator !== "-" || node.argument.type !== "Literal") {
          reportInside(node);
        }
      },
    };
  },
};

function isFunction(node: Node): boolean {
  return ["ArrowFunctionExpression", "FunctionDeclaration", "FunctionExpression"].includes(node.type);
}

// a.map(…) に渡した関数なら map
function receivingMethod(node: Node): string | null {
  const { parent } = node;
  return parent?.type === "CallExpression" &&
    parent.callee.type === "MemberExpression" &&
    parent.callee.property.type === "Identifier"
    ? parent.callee.property.name
    : null;
}

// promise.catch(…) か、promise.then(…, …) の2つめに渡した関数か
function handlesRejection(node: Node): boolean {
  const method = receivingMethod(node);
  return (
    method === "catch" ||
    (method === "then" && node.parent?.type === "CallExpression" && node.parent.arguments[1] === node)
  );
}

// 失敗したときに動く catch か関数の中にあれば、その catch か関数
function failureHandler(node: Node): Node | null {
  let owner: Node | null = node.parent;
  while (owner !== null && owner.type !== "CatchClause" && !isFunction(owner)) {
    owner = owner.parent;
  }
  return owner !== null && (owner.type === "CatchClause" || handlesRejection(owner)) ? owner : null;
}

function rethrows(handler: Node): boolean {
  if (handler.type !== "CatchClause" && handler.type !== "ArrowFunctionExpression") {
    return false;
  }
  return handler.body.type === "BlockStatement" && handler.body.body.at(-1)?.type === "ThrowStatement";
}

const EMPTY_VALUE = /^(?:null|undefined|""|\[\]|\{\}|new (?:Array|Map|Set)(?:<.*>)?\(\))(?: as .*)?$/su;

const failures: CreateRule = {
  create: (context) => {
    const isEmptyValue = (node: Node): boolean =>
      node.type === "ConditionalExpression"
        ? isEmptyValue(node.consequent) || isEmptyValue(node.alternate)
        : EMPTY_VALUE.test(context.sourceCode.getText(node));
    const report = (node: Node): void => {
      context.report({
        node,
        message:
          '失敗を null や空の値に変えない。呼び出し側が失敗に気づける型（{ kind: "failed", … } など）を返すか、例外をそのまま伝える',
      });
    };
    return {
      ReturnStatement(node): void {
        if (node.argument !== null && isEmptyValue(node.argument) && failureHandler(node) !== null) {
          report(node);
        }
      },
      AssignmentExpression(node): void {
        const handler = failureHandler(node);
        // 後始末をして投げ直すなら、失敗は伝わる
        if (node.left.type === "Identifier" && isEmptyValue(node.right) && handler !== null && !rethrows(handler)) {
          report(node);
        }
      },
      ArrowFunctionExpression(node): void {
        if (isEmptyValue(node.body) && handlesRejection(node)) {
          report(node);
        }
      },
    };
  },
};

// describe(…) や describe.each(…)(…) に渡した関数なら describe
function receivingRoot(node: Node): string | null {
  let callee: Node | null = node.parent?.type === "CallExpression" ? node.parent.callee : null;
  while (callee?.type === "CallExpression" || callee?.type === "MemberExpression") {
    callee = callee.type === "CallExpression" ? callee.callee : callee.object;
  }
  return callee?.type === "Identifier" ? callee.name : null;
}

// 渡した関数を、その場で呼ぶもの
const IMMEDIATE_METHODS = new Set(["every", "filter", "find", "flatMap", "forEach", "from", "map", "reduce", "some"]);

const calls: CreateRule = {
  create: (context) => {
    const product = new Set<string>();
    // integer().map(…) に渡した関数は、test の中で assert が呼ぶ
    const fastCheck = new Set<string>();
    const runsImmediately = (node: Node): boolean => {
      const root = receivingRoot(node);
      return (
        root === "describe" ||
        (IMMEDIATE_METHODS.has(receivingMethod(node) ?? "") && (root === null || !fastCheck.has(root)))
      );
    };
    return {
      ImportDeclaration(node): void {
        for (const { local } of node.specifiers) {
          if (node.source.value.startsWith(".")) {
            product.add(local.name);
          } else if (node.source.value === "fast-check") {
            fastCheck.add(local.name);
          }
        }
      },
      CallExpression(node): void {
        let owner: Node | null = node.parent;
        while (owner !== null && (!isFunction(owner) || runsImmediately(owner))) {
          owner = owner.parent;
        }
        if (node.callee.type === "Identifier" && product.has(node.callee.name) && owner === null) {
          context.report({
            node,
            message:
              "製品の関数は test の中で呼ぶ。外で呼ぶと、どのテストが何を確かめたかを、ミューテーションテストが区別できない。表には、入力と期待値だけを書く",
          });
        }
      },
    };
  },
};

export default { meta: { name: "local" }, rules: { assertions, calls, comments, exports, failures } };
