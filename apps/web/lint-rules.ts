// Oxlint にない規則。.oxlintrc.json の jsPlugins が読む
import type { RuleTester } from "oxlint/plugins-dev";

// Oxlint は規則の型を公開していないので、公開している RuleTester から取り出す
type CreateRule = Exclude<Parameters<RuleTester["run"]>[1], { createOnce: unknown }>;
type Context = Parameters<CreateRule["create"]>[0];
type Comment = ReturnType<Context["sourceCode"]["getAllComments"]>[number];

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
    const reportInside = (node: NonNullable<Parameters<Context["sourceCode"]["getText"]>[0]>): void => {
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

export default { meta: { name: "local" }, rules: { assertions, comments, exports } };
