// フォルダの構成と依存の向きについての、Oxlint にない規則。.oxlintrc.json の jsPlugins が読む
import type { CreateRule, Node } from "./lint-rules.ts";

const SOURCE = new URL("src/", import.meta.url).href;

// URL で特別な意味を持つ文字がパスにあると、src の外とみなしてしまう
function fileUrl(filename: string): URL {
  return new URL(`file://${filename.replaceAll(/[%#?]/gu, (character) => encodeURIComponent(character))}`);
}

// src からの場所をフォルダとファイルに分けたもの。src の外なら null
function segments(url: URL): readonly string[] | null {
  return url.href.startsWith(SOURCE) ? url.href.slice(SOURCE.length).split("/") : null;
}

// app か、features/order のような、依存をまとめて考える範囲
function areaOf(url: URL): string | null {
  const [layer, name] = segments(url) ?? [];
  if (layer === undefined || layer === "app") {
    return layer ?? null;
  }
  return `${layer}/${name ?? ""}`;
}

function canUse(from: string, to: string): boolean {
  return from === to || from === "app" || to.startsWith("shared/");
}

// 読み込むファイルの相対パス。ライブラリーなら null
function relativePath(source: Node): string | null {
  const value = source.type === "TemplateLiteral" ? source.quasis[0]?.value.cooked : "value" in source && source.value;
  return typeof value === "string" && value.startsWith(".") ? value : null;
}

const direction: CreateRule = {
  create: (context) => {
    const file = fileUrl(context.filename);
    const check = (source: Node | null): void => {
      const path = source && relativePath(source);
      if (source === null || path === null) {
        return;
      }
      const from = areaOf(file);
      const to = areaOf(new URL(path, file));
      if (from === null) {
        return;
      }
      if (to === null) {
        context.report({
          node: source,
          message: "src の外のファイルは使えない。lint とテストの対象にならないので、必要な処理は src の中に書く",
        });
      } else if (!canUse(from, to)) {
        context.report({
          node: source,
          message: `${from} から ${to} は使えない。機能どうしは app で組み合わせ、2つ以上の機能で使うものは shared/<目的の名前> に移す`,
        });
      }
    };
    return {
      ExportAllDeclaration: ({ source }): void => {
        check(source);
      },
      ExportNamedDeclaration: ({ source }): void => {
        check(source);
      },
      ImportDeclaration: ({ source }): void => {
        check(source);
      },
      ImportExpression: ({ source }): void => {
        check(source);
      },
      TSImportType: ({ source }): void => {
        check(source);
      },
    };
  },
};

const KIND = /^(?:common|components?|constants?|contexts?|helpers?|hooks?|libs?|misc|types?|utils?)$/u;

const folders: CreateRule = {
  create: (context) => ({
    Program(node): void {
      const path = segments(fileUrl(context.filename));
      if (path === null) {
        return;
      }
      const parents = path.slice(0, -1);
      const [layer, name] = parents;
      const isNamed = (layer === "features" || layer === "shared") && name !== undefined;
      if (layer !== "app" && !isNamed) {
        context.report({ node, message: "ファイルは app、features/<機能>、shared/<目的の名前> のどれかに置く" });
      }
      const kind = parents.find((parent) => KIND.test(parent));
      if (kind !== undefined) {
        context.report({
          node,
          message: `${kind} のような種類の名前でフォルダを分けない。何のためのものかが分かる名前にする`,
        });
      }
    },
  }),
};

export default { meta: { name: "structure" }, rules: { direction, folders } };
