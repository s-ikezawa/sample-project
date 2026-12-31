import "@typespec/http";
import "@typespec/openapi";
import "./problem.tsp";
import "./signup.tsp";

using Http;
using OpenAPI;

/**
 * `apps/web` が使う API。次の決まりは、すべての API に共通する。
 * `/health` と、【サンプル実装】と書いた API は、この仕様の対象にしない。
 * HTTP のリクエストとして読めず、アプリの処理に届かないものも、対象にしない。
 *
 * ## リクエスト
 *
 * - `Content-Type` は種類の名前だけを、大文字と小文字を区別せずに比べる。`application/json; charset=utf-8` も受け付ける。
 * - 本文が必要な API で、`Content-Type` がないか、`application/json` でなければ、415 を返す。
 * - `Content-Encoding` があれば、`Accept-Encoding: identity` を付けて 415 を返す。
 * - `Accept` は見ない。406 は返さない。
 * - 本文が 8192 バイトを超えたら、残りを読まずに 413 を返す。`Content-Length` がないときも同じ。
 * - 本文が空のとき、UTF-8 として正しくないとき、RFC 8259 の JSON でないときは、400 を返す。先頭に BOM があるときと、入れ子が100段を超えるときも 400 を返す。
 * - 本文の JSON に同じ名前の項目が2つあれば、最後の値を使う。
 * - 仕様にない項目は、無視する。
 *
 * ## エラーの応答
 *
 * - エラーの応答は、404 と 405 も含めて、すべて RFC 9457 の Problem Details にする。ただし、`HEAD` への応答には本文を付けない。
 * - どのエラーも `status` は応答のステータスと同じ値にし、422 のほかは `type` を `about:blank` にする。
 * - RFC 9110 と RFC 5789 にないメソッドには、`title` が `Not Implemented` の 501 を返す。
 * - この仕様の型にない項目は、応答に付けない。
 * - パスは、完全に一致するものだけを受け付ける。`/signups/` は、仕様にないパスとして扱う。
 * - 仕様にないパスには、`title` が `Not Found` の 404 を返す。
 * - 仕様にあるパスの、仕様にないメソッドには、`title` が `Method Not Allowed` の 405 を、使えるメソッドを並べた `Allow` を付けて返す。
 * - いくつものエラーに当てはまるときは、501、404、405、415、413、400、422、429、503 の順に、先に当てはまったものだけを返す。
 * - ほかのどれにも当てはまらない、想定していないエラーは 500 を返す。
 * - エラーの応答には、422 の `detail` も含めて、原因の例外、SQL、接続先、入力された値を入れない。
 *
 * ## ログ
 *
 * - メールアドレス、リクエストの本文、メールに書いたリンク、IP アドレスは、成功でもエラーでも、ログに出さない。
 */
@service(#{ title: "サンプル API" })
@info(#{ version: "0.0.0" })
namespace Api;
