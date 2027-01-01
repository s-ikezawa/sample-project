import "@typespec/http";
import "@typespec/openapi";

using Http;
using OpenAPI;

namespace Api;

/**
 * エラーの応答（RFC 9457 の Problem Details）。
 *
 * ステータスだけで意味が決まるので、`type` は `about:blank`、`title` は RFC 9110 と RFC 6585 のステータスの名前にする。
 * すべての API に共通の決まりは main.tsp に書く。
 * `https://example.com` は、本番のドメインが決まるまでの仮の値で、公開の前に変える。
 */
@error
@extension("x-problem", true)
model Problem<Status extends int32, Title extends string> {
  @statusCode statusCode: Status;
  @header contentType: "application/problem+json";
  type: "about:blank";
  title: Title;

  /** 応答のステータスと同じ値 */
  status: Status;
}

/** 本文を JSON として読めない */
model BadRequest is Problem<400, "Bad Request">;

/** 仕様にないパス。どの API の応答にも並べない */
model NotFound is Problem<404, "Not Found">;

/** 仕様にあるパスの、仕様にないメソッド。どの API の応答にも並べない */
model MethodNotAllowed is Problem<405, "Method Not Allowed"> {
  /** 使えるメソッドを `, ` でつないだもの */
  @header allow: string;
}

/** RFC 9110 と RFC 5789 にないメソッド。どの API の応答にも並べない */
model NotImplemented is Problem<501, "Not Implemented">;

/** 本文が大きすぎる */
model ContentTooLarge is Problem<413, "Content Too Large">;

/** `Content-Type` が `application/json` でないか、`Content-Encoding` がある */
model UnsupportedMediaType is Problem<415, "Unsupported Media Type"> {
  /** `Content-Encoding` があるときだけ付ける */
  @header acceptEncoding?: "identity";
}

/** 決められた回数を超えた */
model TooManyRequests is Problem<429, "Too Many Requests"> {
  detail: "短い時間に何度も送られたので、受け付けられません。時間をおいて送り直してください";

  /** もう一度受け付けるまでの秒数。1以上で、端数は切り上げる */
  @minValue(1)
  @header
  retryAfter: int32;
}

/** 想定していないエラーが起きた */
model InternalServerError is Problem<500, "Internal Server Error">;

/** 応答までに必要なサービスを使えず、今は処理できない */
model ServiceUnavailable is Problem<503, "Service Unavailable">;

/** JSON としては読めるが、値が正しくない。RFC 9457 の 3 の例と同じ形で、正しくない値を1つにつき1件ずつ並べる */
@error
@extension("x-problem", true)
model ValidationError {
  @statusCode statusCode: 422;
  @header contentType: "application/problem+json";
  type: "https://example.com/problems/validation-error";
  title: "入力した内容が正しくありません";
  status: 422;
  @minItems(1) errors: InvalidValue[];
}

model InvalidValue {
  /** 人が読むための説明。画面の文言には使わない */
  detail: string;

  /** 正しくない値の場所を、`#` で始まる JSON Pointer（RFC 6901）で表したもの。例: `#/email` */
  pointer: string;
}
