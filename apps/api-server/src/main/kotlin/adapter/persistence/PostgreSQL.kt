package adapter.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.jdbi.v3.core.Jdbi

/**
 * PostgreSQL への接続。複数の接続を開いたままにして使い回す。
 *
 * つながらなければ、作るときに例外を投げる。使い終わったら閉じる。
 *
 * @param url `jdbc:postgresql://` で始まる接続先
 * @param user データの読み書きだけができる利用者。表の作成や変更ができる利用者は使わない
 * @param password [user] のパスワード
 * @param io [dispatcher] のスレッドを分ける元
 */
class PostgreSQL(
  url: String,
  user: String,
  password: String,
  io: CoroutineDispatcher = Dispatchers.IO,
) : AutoCloseable {
  private val pool = HikariDataSource(
    HikariConfig().also { config ->
      config.jdbcUrl = url
      config.username = user
      config.password = password
    },
  )

  /** SQL を実行する入り口。応答を待つ間はスレッドをふさぐので、[dispatcher] で動かす。 */
  val jdbi: Jdbi = Jdbi.create(pool)

  /**
   * DB の応答を待つ処理を動かす場所。
   *
   * サーバーもリクエストの処理に `Dispatchers.IO` を使う。そのまま使うと、DB を待つ処理だけでスレッドがふさがり、
   * DB を使わないリクエストにも答えられなくなるので、スレッドを分ける。
   * 接続より多く動かしても、接続が空くのを待つだけなので、スレッドの数は接続の数にそろえる。
   */
  val dispatcher: CoroutineDispatcher = io.limitedParallelism(parallelism = pool.maximumPoolSize)

  /** すべての接続を閉じる。 */
  override fun close() {
    pool.close()
  }
}
