import { RuleTester } from "oxlint/plugins-dev";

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
