import { RuleTester } from "oxlint/plugins-dev";

import statePlugin from "./lint-rules-state.ts";
import structurePlugin from "./lint-rules-structure.ts";
import plugin from "./lint-rules.ts";

const tester = new RuleTester({ languageOptions: { parserOptions: { lang: "tsx" } } });

tester.run("コメントは /** … */ の説明だけを書ける", plugin.rules.comments, {
  valid: [
    "/** 数量。1 から 100 まで。 */\nconst a = 1;",
    "/**\n * 数量。\n */\nconst a = 1;",
    'const url = "https://a";',
  ],
  invalid: [
    { code: "// 数を足す\nconst a = 1;", errors: 1 },
    { code: "/* 数を足す */\nconst a = 1;", errors: 1 },
    { code: "//* 数を足す\nconst a = 1;", errors: 1 },
    { code: "/** */\nconst a = 1;", errors: 1 },
    { code: "/**\n *\n */\nconst a = 1;", errors: 1 },
    { code: "const a = <p>{/* 見出し */}</p>;", errors: 1 },
  ],
});

tester.run("as の中に処理を書けない", plugin.rules.assertions, {
  valid: [
    'const a = { b: "c", d: [1, -2] } as const;',
    "const a = { b: () => 1 } satisfies A;",
    'const a = "b" as const;\nconst c = () => 1;',
  ],
  invalid: [
    { code: "const a = { b: () => 1 } as const;", errors: 1 },
    { code: "const a = { b: function () {} } as const;", errors: 1 },
    { code: "const a = { b: c ? 1 : 2 } as const;", errors: 1 },
    { code: "const a = [b + 1] as const;", errors: 1 },
    { code: "const a = [b && c] as const;", errors: 1 },
    { code: "const a = [!b] as const;", errors: 1 },
    { code: "const a = [b?.c] as const;", errors: 1 },
    { code: "const a = `b${c}` as const;", errors: 1 },
    { code: "const a = f() as A;", errors: 1 },
    { code: "const a = new B() as A;", errors: 1 },
    { code: "const a = [[f()] as const, 1] as const;", errors: 1 },
  ],
});

tester.run("公開するものには /** … */ の説明が要る", plugin.rules.exports, {
  valid: [
    "/** 説明。 */\nexport function f() {}",
    "/** 説明。 */\nexport const a = 1;",
    "/** 説明。 */\nexport type A = string;",
    "function f() {}",
  ],
  invalid: [
    { code: "export function f() {}", errors: 1 },
    { code: "export const a = 1;", errors: 1 },
    { code: "export type A = string;", errors: 1 },
    { code: "// 説明\nexport const a = 1;", errors: 1 },
    { code: "/** 説明。 */\nconst b = 1;\nexport const a = b;", errors: 1 },
    { code: "const a = 1;\n/** 説明。 */\nexport { a };", errors: 1 },
    { code: '/** 説明。 */\nexport { a } from "./a.ts";', errors: 1 },
    { code: '/** 説明。 */\nexport * from "./a.ts";', errors: 1 },
  ],
});

tester.run("失敗を null や空の値に変えられない", plugin.rules.failures, {
  valid: [
    'function f() { try { return g(); } catch { return { kind: "failed" }; } }',
    "function f() { try { return new URL(a) !== null; } catch { return false; } }",
    "function f() { if (a) { return null; } return b; }",
    "function f() { try { return g(); } catch (error) { h(() => { return null; }); throw error; } }",
    'g().catch(() => ({ kind: "failed" }));',
    "a.map(() => null);",
    "function f() { try { return g(); } catch { return fallback; } }",
    "function f() { try { return g(); } catch { return [1]; } }",
    "function f() { try { g(); } catch { return; } }",
    "function f() { let a = null; try { a = g(); } catch { a = fallback; } }",
    "function f() { try { g(); } catch { ref.current = null; } }",
    "g().then(() => null, h);",
    "g().set(h, () => null);",
    "let a = 1; a = null;",
    "function f() { try { return g(); } catch (error) { session = undefined; throw error; } }",
    "g().catch((error) => { session = undefined; throw error; });",
    "function f() { try { return g(); } catch { return a || null; } }",
    "function f() { try { return g(); } catch { return [].concat(a); } }",
    "function f() { try { return g(); } catch { return a ? b : c; } }",
    "function f() { try { g(); } catch { function h() { return null; } throw h; } }",
  ],
  invalid: [
    { code: "function f() { try { return g(); } catch { return new Set(); } }", errors: 1 },
    { code: "function f() { let a; try { a = g(); } catch { a = null; } return a; }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return a ? null : b; } }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return a ? b : []; } }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return new Map<string, number>(); } }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return [] as string[]; } }", errors: 1 },
    { code: "g().then(h, () => null);", errors: 1 },
    { code: "g().catch(function () { return null; });", errors: 1 },
    { code: "function f() { try { return g(); } catch { return null; } }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return undefined; } }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return []; } }", errors: 1 },
    { code: "function f() { try { return g(); } catch { return {}; } }", errors: 1 },
    { code: 'function f() { try { return g(); } catch { return ""; } }', errors: 1 },
    { code: "function f() { try { return g(); } catch { if (a) { return null; } throw b; } }", errors: 1 },
    { code: "g().catch(() => null);", errors: 1 },
    { code: "g().catch(() => { return []; });", errors: 1 },
  ],
});

tester.run("useState の配列とオブジェクトは readonly にする", statePlugin.rules.readonly, {
  valid: [
    "f([]);",
    "f<string[]>([]);",
    "const [a] = useState();",
    'const [a] = useState("b" as Kind);',
    "const [a] = useState(() => { const b = []; return b.length; });",
    "const [a] = useState(() => { if (b) { return 1; } });",
    "const [a] = useState<{ b(): void }>(c);",
    "const [a] = useState(false);",
    'const [a] = useState("");',
    "const [a] = useState<readonly string[]>([]);",
    "const [a] = useState<ReadonlySet<string>>(new Set());",
    "const [a] = useState<{ readonly b: number }>({ b: 1 });",
    "const [a] = useState<Quantity | null>(null);",
  ],
  invalid: [
    { code: "const [a] = useState([]);", errors: 1 },
    { code: "const [a] = useState({ b: 1 });", errors: 1 },
    { code: "const [a] = useState(() => [1]);", errors: 1 },
    { code: "const [a] = useState<string[]>([]);", errors: 1 },
    { code: "const [a] = useState<string[] | null>(null);", errors: 1 },
    { code: "const [a] = useState(() => { return [1]; });", errors: 1 },
    { code: "const [a] = useState(new Set<string>());", errors: 1 },
    { code: "const [a] = useState(() => new Map());", errors: 1 },
    { code: "const [a] = useState(b as string[]);", errors: 1 },
    { code: "const [a] = useState<Array<string>>(b);", errors: 1 },
    { code: "const [a] = useState<Map<string, string>>(b);", errors: 1 },
    { code: "const [a] = useState<[string]>(b);", errors: 1 },
    { code: "const [a] = useState<Set<string>>(new Set());", errors: 1 },
    { code: "const [a] = useState<{ b: number }>({ b: 1 });", errors: 1 },
    { code: "const [a] = useState<{ readonly b: number; c: number }>(d);", errors: 1 },
  ],
});

tester.run("props を state の最初の値に写せない", statePlugin.rules.initial, {
  valid: [
    "function A({ count }) { f(count); }",
    "function A({ defaultCount }) { const [a] = useState(defaultCount); }",
    "function A(props) { const [a] = useState(props.initialCount); }",
    "function A({ initialOrder }) { const [a] = useState(initialOrder.count); }",
    "function A({ initialNames }) { const [a] = useState(() => initialNames.map((name) => name.trim())); }",
    "function A({ count }) { const [a] = useState({ count: 1 }); return count; }",
    "function A({ send }) { const [a, b] = useReducer(next, initialState); return send; }",
    "function A({ next }) { const [a, b] = useReducer(next, 0); }",
    "function A() { const count = 1; const [a] = useState(count); }",
    "function A() { let count; const [a] = useState(count); }",
    "function A() { const b = { c: 1 }; const d = b.c; const [a] = useState(d); }",
    "function A({ createStore }) { const [a] = useState(() => createStore()); }",
    "function A(props) { const { initialCount: start } = props; const [a] = useState(start); }",
    "function A({ initialCount: start }) { const [a] = useState(start); }",
    "function A() { function f() {} const [a] = useState(f); }",
    "function A({ count }) { const [a] = useMemo(count, count); }",
    "function A({ initialCount }) { const [a] = useState(initialCount); }",
    "function A({ b }) { const [a] = useState(false); return b; }",
    "function A() { const b = useId(); const [a] = useState(b); }",
  ],
  invalid: [
    { code: "function A({ count }) { const [a] = useState(count); }", errors: 1 },
    { code: "function A(props) { const [a] = useState(props.count); }", errors: 1 },
    { code: 'function A({ user }) { const [a] = useState(user?.name ?? ""); }', errors: 1 },
    { code: "function A({ user }) { const [a] = useState(user.name.trim()); }", errors: 1 },
    { code: "function A({ count }) { const [a] = useState(String(count)); }", errors: 1 },
    { code: "function A({ user }) { const [a] = useState({ name: user.name }); }", errors: 1 },
    { code: "function A({ name }) { const [a] = useState({ name }); }", errors: 1 },
    { code: "function A({ uninitialized }) { const [a] = useState(uninitialized); }", errors: 1 },
    { code: "function A(props) { const { count } = props; const [a] = useState(count); }", errors: 1 },
    { code: "function A({ user }) { const name = user?.name; const [a] = useState(name); }", errors: 1 },
    { code: "function A({ user }) { const name = user.name.trim(); const [a] = useState(name); }", errors: 1 },
    { code: 'function A({ user }) { const name = user.name || "b"; const [a] = useState(name); }', errors: 1 },
    { code: "function A({ user }) { const [a, b] = useReducer(next, user.name); }", errors: 1 },
    { code: "function A({ user }) { const [a, b] = useReducer(next, null, () => user.name); }", errors: 1 },
    { code: "function A({ count }) { function useB() { return useState(count); } }", errors: 1 },
    { code: "const A = ({ order }) => { const [a] = useState(() => order.count); };", errors: 1 },
  ],
});

const IMPORT = 'import { MAX, next } from "./a.ts";\n';

tester.run("製品の関数は test の中だけで呼べる", plugin.rules.calls, {
  valid: [
    `${IMPORT}test("a", () => { expect(next(1)).toBe(2); });`,
    `${IMPORT}describe("a", () => { test("b", () => { next(1); }); });`,
    `${IMPORT}describe("a", () => { const after = (events) => events.reduce(next); });`,
    `${IMPORT}describe("a", () => { test.each([[MAX, 1]])("b", (c) => { next(c); }); });`,
    `${IMPORT}const values = Array.from({ length: MAX });`,
    `${IMPORT}test.each(next)("a", () => {});`,
    `${IMPORT}test.skip("a", () => { next(1); });`,
    `${IMPORT}import { integer } from "fast-check";\nconst a = integer({ min: 1 }).map((b) => next(b));`,
    `${IMPORT}import { integer } from "fast-check";\nconst a = integer().filter((b) => next(b));`,
    `${IMPORT}test("a", () => { [1].map((b) => next(b)); });`,
    'import { describe } from "vitest";\ndescribe("a", () => {});',
  ],
  invalid: [
    { code: `${IMPORT}const a = next(1);`, errors: 1 },
    { code: `${IMPORT}describe("a", () => { const b = next(1); });`, errors: 1 },
    { code: `${IMPORT}describe.each([1])("a", () => { const b = next(1); });`, errors: 1 },
    { code: `${IMPORT}describe("a", () => { test.each([next(1)])("b", () => {}); });`, errors: 1 },
    { code: `${IMPORT}const a = [1].map((b) => next(b));`, errors: 1 },
    { code: `${IMPORT}const a = values.filter((b) => next(b));`, errors: 1 },
  ],
});

const file = (path: string): string => decodeURIComponent(new URL(path, import.meta.url).pathname);
const ORDER = file("src/features/order/a.ts");
const SHARED = file("src/shared/money/a.ts");

tester.run("機能から使えるのは同じ機能と shared だけで、app はすべてを使える", structurePlugin.rules.direction, {
  valid: [
    { code: 'import { a } from "./b.ts";', filename: ORDER },
    { code: 'import { a } from "../b.ts";', filename: file("src/features/order/c/a.ts") },
    { code: 'import { a } from "../../shared/money/a.ts";', filename: ORDER },
    { code: 'import { a } from "../date/a.ts";', filename: SHARED },
    { code: 'import { a } from "../features/order/a.ts";', filename: file("src/app/a.ts") },
    { code: 'import { useState } from "react";', filename: ORDER },
    { code: 'import { a } from "./src/features/order/a.ts";', filename: file("a.ts") },
    { code: "export const a = 1;", filename: ORDER },
  ],
  invalid: [
    { code: 'import { a } from "../cart/a.ts";', filename: ORDER, errors: 1 },
    { code: 'import type { A } from "../cart/a.ts";', filename: ORDER, errors: 1 },
    { code: 'import "../orders/a.ts";', filename: ORDER, errors: 1 },
    { code: 'import { a } from "../../app/a.ts";', filename: ORDER, errors: 1 },
    { code: 'import { a } from "../../features/order/a.ts";', filename: SHARED, errors: 1 },
    { code: 'import { a } from "../../app/a.ts";', filename: SHARED, errors: 1 },
    { code: 'export { a } from "../cart/a.ts";', filename: ORDER, errors: 1 },
    { code: 'export * from "../cart/a.ts";', filename: ORDER, errors: 1 },
    { code: 'const a = import("../cart/a.ts");', filename: ORDER, errors: 1 },
    { code: "const a = import(`../cart/a.ts`);", filename: ORDER, errors: 1 },
    { code: 'type A = import("../cart/a.ts").A;', filename: ORDER, errors: 1 },
  ],
});

tester.run("src の中から、prototype などの src の外のファイルは使えない", structurePlugin.rules.direction, {
  valid: [{ code: 'import { a } from "../prototype/a.ts";', filename: file("vite.config.ts") }],
  invalid: [
    { code: 'import { a } from "../../../../prototype/a.ts";', filename: ORDER, errors: 1 },
    { code: 'import { a } from "../../../../prototype/a.ts";', filename: SHARED, errors: 1 },
    { code: 'import { a } from "../../../prototype/a.ts";', filename: file("src/app/a.ts"), errors: 1 },
    { code: 'import { a } from "../../a.ts";', filename: file("src/app/a.ts"), errors: 1 },
  ],
});

tester.run("ファイルは決めたフォルダに、目的の名前で置く", structurePlugin.rules.folders, {
  valid: [
    { code: "a;", filename: file("src/app/a.ts") },
    { code: "a;", filename: ORDER },
    { code: "a;", filename: SHARED },
    { code: "a;", filename: file("src/features/order/form/a.ts") },
    { code: "a;", filename: file("vite.config.ts") },
  ],
  invalid: [
    { code: "a;", filename: file("src/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/pages/order/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/features/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/shared/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/shared/utils/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/shared/util/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/features/order/components/a.ts"), errors: 1 },
    { code: "a;", filename: file("src/app/hooks/a.ts"), errors: 1 },
  ],
});
