package io.kotest.provided

import io.kotest.core.config.AbstractProjectConfig
import io.kotest.core.extensions.Extension
import io.kotest.core.listeners.FinalizeSpecListener
import io.kotest.core.names.DuplicateTestNameMode
import io.kotest.core.spec.Spec
import io.kotest.core.test.AssertionMode
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestType
import io.kotest.engine.test.TestResult
import io.kotest.property.PropertyTesting
import kotlin.reflect.KClass

/**
 * 仕様を確かめていないテストを失敗にする、すべてのテストに効く設定。
 *
 * Kotest は、このパッケージと名前のクラスだけを設定として読む。
 */
class ProjectConfig : AbstractProjectConfig() {
  override val assertionMode = AssertionMode.Error
  override val duplicateTestNameMode = DuplicateTestNameMode.Error
  override val failOnEmptyTestSuite = true
  override val failOnIgnoredTests = true
  override val extensions: List<Extension> = listOf(element = EmptySpecListener)

  override suspend fun beforeProject() {
    PropertyTesting.defaultSeed = PROPERTY_SEED
    PropertyTesting.writeFailedSeed = false
    loaded = true
  }

  companion object {
    /**
     * `checkAll` が試す値の元になる番号。
     *
     * 固定しないと、実行のたびに違う値を試し、同じコードでもたまに失敗する。
     * 代わりに、一度見逃した間違いは、何度動かしても見逃す。番号かテスト名を変えると、別の値を試す。
     */
    private const val PROPERTY_SEED = 1L

    /** Kotest がこの設定を読んだか。読まれなくても、ほかのテストは成功してしまう。 */
    var loaded = false
      private set
  }
}

/** テストが1つもないクラスと `context` を失敗にする。Kotest の設定だけでは、どちらも成功になる。 */
private object EmptySpecListener : FinalizeSpecListener {
  override suspend fun finalizeSpec(
    kclass: KClass<out Spec>,
    results: Map<TestCase, TestResult>,
  ) {
    val parents = results.keys.map { it.parent?.descriptor }.toSet()
    val empty = results
      .filter { (case, result) -> case.type == TestType.Container && result.isSuccess && case.descriptor !in parents }
      .keys
      .map { it.name.name }
    check(value = results.isNotEmpty()) { "${kclass.simpleName} に、動いたテストがない" }
    check(value = empty.isEmpty()) {
      "テストのない context がある: $empty（withData は context を作るので、ループの中に test を書く）"
    }
  }
}
