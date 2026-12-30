// ユニットテスト（*.test.ts）の前に読まれる
import { configureGlobal } from "fast-check";

// seed を固定しないと、実行のたびに違う値を試し、同じコードでもたまに失敗する。
// 代わりに、一度見逃した間違いは何度動かしても見逃すので、試す数を既定の100から増やす
configureGlobal({ seed: 1, numRuns: 1000 });
