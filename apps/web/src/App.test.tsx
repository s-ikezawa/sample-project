import { expect, test } from "vitest";
import { render } from "vitest-browser-react";

import { App } from "./App.tsx";

test("見出しに、アプリの名前を出す", async () => {
  const screen = await render(<App />);

  await expect.element(screen.getByRole("heading", { level: 1 })).toHaveTextContent("sample-project");
});
