import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react()],
  // 番号が使われていたら、別の番号に変えずに失敗する
  server: { host: "127.0.0.1", port: 5173, strictPort: true },
});
