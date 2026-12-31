package adapter.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource

/**
 * PostgreSQL への接続をまとめて管理するプールを作る。
 *
 * つながらなければ例外を投げる。使い終わったら閉じる。
 *
 * @param url `jdbc:postgresql://` で始まる接続先
 * @param user データの読み書きだけができる利用者。表の作成や変更ができる利用者は使わない
 * @param password [user] のパスワード
 */
fun openDatabase(
  url: String,
  user: String,
  password: String,
): HikariDataSource {
  val config = HikariConfig()
  config.jdbcUrl = url
  config.username = user
  config.password = password
  return HikariDataSource(config)
}
