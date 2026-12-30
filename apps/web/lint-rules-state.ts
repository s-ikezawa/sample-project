// React の state についての、Oxlint にない規則。.oxlintrc.json の jsPlugins が読む
import type { CreateRule, Node, Scope } from "./lint-rules.ts";

type Call = Extract<Node, { type: "CallExpression" }>;
type Name = Extract<Node, { type: "Identifier" }>;

function isMutableCollection(node: Node): boolean {
  return node.type === "Identifier" && ["Array", "Map", "Set"].includes(node.name);
}

// 名前の付いた型の中身は、構文だけでは分からないので見ない
function isMutableType(node: Node): boolean {
  return (
    node.type === "TSArrayType" ||
    node.type === "TSTupleType" ||
    (node.type === "TSTypeReference" && isMutableCollection(node.typeName)) ||
    (node.type === "TSTypeLiteral" &&
      node.members.some((member) => member.type === "TSPropertySignature" && !member.readonly)) ||
    (node.type === "TSUnionType" && node.types.some((type) => isMutableType(type)))
  );
}

function isMutableValue(node: Node): boolean {
  return (
    node.type === "ArrayExpression" ||
    node.type === "ObjectExpression" ||
    (node.type === "NewExpression" && isMutableCollection(node.callee)) ||
    (node.type === "TSAsExpression" && isMutableType(node.typeAnnotation))
  );
}

// () => … なら、関数が返す値
function returnedValue(node: Node): Node | null {
  if (node.type !== "ArrowFunctionExpression") {
    return node;
  }
  if (node.body.type !== "BlockStatement") {
    return node.body;
  }
  const last = node.body.body.at(-1);
  return last?.type === "ReturnStatement" ? last.argument : null;
}

const readonly: CreateRule = {
  create: (context) => ({
    CallExpression(node): void {
      if (node.callee.type !== "Identifier" || node.callee.name !== "useState") {
        return;
      }
      const type = node.typeArguments?.params[0];
      const [argument] = node.arguments;
      const value = argument === undefined ? null : returnedValue(argument);
      if (type === undefined ? value !== null && isMutableValue(value) : isMutableType(type)) {
        context.report({
          node,
          message:
            "useState<readonly string[]> や useState<ReadonlySet<string>> のように、readonly の型を付ける。付けないと、直接の書き換えを検査で見つけられない",
        });
      }
    },
  }),
};

// state の最初の値を渡す引数。useReducer(next, 値, 値から state を作る関数) は2つ
function initialArguments(node: Call): readonly Node[] {
  if (node.callee.type !== "Identifier") {
    return [];
  }
  if (node.callee.name === "useState") {
    return node.arguments;
  }
  return node.callee.name === "useReducer" ? node.arguments.slice(1) : [];
}

// state の最初の値の中にあれば、その useState か useReducer の呼び出し
function initializedState(node: Node): Call | null {
  let child = node;
  while (child.parent !== null) {
    const { parent } = child;
    if (parent.type === "CallExpression" && initialArguments(parent).includes(child)) {
      return parent;
    }
    child = parent;
  }
  return null;
}

// a.b、a?.b、a.b()、a ?? b の a
function rootName(node: Node): string | null {
  if (node.type === "ChainExpression") {
    return rootName(node.expression);
  }
  if (node.type === "LogicalExpression") {
    return rootName(node.left);
  }
  if (node.type === "CallExpression" && node.callee.type === "MemberExpression") {
    return rootName(node.callee);
  }
  if (node.type === "MemberExpression") {
    return rootName(node.object);
  }
  return node.type === "Identifier" ? node.name : null;
}

const INITIAL_NAME = /^(?:initial|default)/u;

// { initialCount: count } の count か
function isRenamedInitial({ parent }: Node): boolean {
  return parent?.type === "Property" && parent.key.type === "Identifier" && INITIAL_NAME.test(parent.key.name);
}

function definingScope(name: string, from: Scope): Scope | null {
  let scope: Scope | null = from;
  while (scope !== null && !scope.set.has(name)) {
    scope = scope.upper;
  }
  return scope;
}

// before より前にある引数か、const { a } = props のように、その引数から取り出した変数か
function comesFromParameter(name: string, from: Scope, before: number): boolean {
  const scope = definingScope(name, from);
  const definition = scope?.set.get(name)?.defs[0];
  if (scope === null || definition === undefined || definition.name.start >= before) {
    return false;
  }
  if (isRenamedInitial(definition.name)) {
    return false;
  }
  if (definition.node.type !== "VariableDeclarator" || definition.node.init === null) {
    return definition.type === "Parameter";
  }
  const source = rootName(definition.node.init);
  return source !== null && comesFromParameter(source, scope, definition.name.start);
}

// 渡された関数を () => createStore() のように呼ぶだけなら、値を写してはいない
function isCallee(node: Name): boolean {
  return node.parent.type === "CallExpression" && node.parent.callee === node;
}

// initialCount や props.initialCount のように、最初の値としてだけ使うと分かる名前か
function isNamedInitial(node: Name): boolean {
  const names = [node.name];
  let parent: Node = node.parent;
  while (parent.type === "MemberExpression" && parent.property.type === "Identifier") {
    names.push(parent.property.name);
    ({ parent } = parent);
  }
  return names.some((name) => INITIAL_NAME.test(name));
}

const initial: CreateRule = {
  create: (context) => ({
    Identifier(node): void {
      const call = initializedState(node);
      const scope = context.sourceCode.getScope(node);
      const isValue = scope.references.some(({ identifier }) => identifier === node);
      if (call === null || !isValue || isCallee(node) || isNamedInitial(node)) {
        return;
      }
      if (comesFromParameter(node.name, scope, call.start)) {
        context.report({
          node,
          message:
            "props を state の最初の値に写さない。変わっても画面が古いままになる。props をそのまま使うか、名前を initial で始めて、使う側で key を付ける",
        });
      }
    },
  }),
};

export default { meta: { name: "state" }, rules: { initial, readonly } };
