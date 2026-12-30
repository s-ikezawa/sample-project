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
}

/** テストが1つもないクラスと `context` を失敗にする。Kotest の設定だけでは、どちらも成功になる。 */
private object EmptySpecListener : FinalizeSpecListener {
  override suspend fun finalizeSpec(
    kclass: KClass<out Spec>,
    results: Map<TestCase, TestResult>,
  ) {
    val parents = results.keys.map { it.parent?.descriptor }.toSet()
    val empty = results.keys.filter { it.type == TestType.Container && it.descriptor !in parents }
    check(value = results.isNotEmpty()) { "${kclass.simpleName} に、動いたテストがない" }
    check(value = empty.isEmpty()) { "テストのない context がある: ${empty.map { it.name.name }}" }
  }
}
