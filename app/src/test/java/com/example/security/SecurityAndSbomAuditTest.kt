package com.example.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SecurityAndSbomAuditTest {

    private fun projectRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".")
        if (dir.name == "app") dir = dir.parentFile ?: dir
        return dir
    }

    @Test
    fun `TC-SEC-01 manifest has zero network or broad storage permissions and allowBackup is false`() {
        val manifest = File(projectRoot(), "app/src/main/AndroidManifest.xml").readText()
        assertFalse("INTERNET permission must not exist", manifest.contains("android.permission.INTERNET"))
        assertFalse("ACCESS_NETWORK_STATE must not exist", manifest.contains("ACCESS_NETWORK_STATE"))
        assertFalse("READ_EXTERNAL_STORAGE must not exist", manifest.contains("READ_EXTERNAL_STORAGE"))
        assertFalse("READ_MEDIA_IMAGES must not exist", manifest.contains("READ_MEDIA_IMAGES"))
        assertTrue("allowBackup must be false", manifest.contains("android:allowBackup=\"false\""))
    }

    @Test
    fun `TC-SEC-02 source code contains zero Chinese APIs CDNs telemetry or network calls`() {
        val srcRoot = File(projectRoot(), "app/src/main/java")
        val forbiddenTerms = listOf(
            "aliyun", "tencent", "baidu", "bytedance", "huawei",
            "deepseek", "qwen", "tongyi", "ernie", "moonshot", "minimax",
            "http://", "https://", "okhttp", "retrofit2", "com.google.firebase",
            "eval("
        )

        val ktFiles = srcRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("Expected Kotlin source files", ktFiles.isNotEmpty())

        for (file in ktFiles) {
            val content = file.readText().lowercase()
            for (term in forbiddenTerms) {
                assertFalse(
                    "Forbidden term '$term' found in ${file.name}",
                    content.contains(term)
                )
            }
        }
    }

    @Test
    fun `TC-SEC-03 bundled local fonts and custom launcher icon exist`() {
        val resDir = File(projectRoot(), "app/src/main/res")
        assertTrue(File(resDir, "font/noto_sans_arabic.ttf").exists())
        assertTrue(File(resDir, "font/amiri.ttf").exists())
        assertTrue(File(resDir, "drawable/img_launcher_fg.png").exists())
        assertTrue(File(resDir, "drawable/img_vault_hero.jpg").exists())
        assertTrue(File(resDir, "mipmap-xxxhdpi/ic_launcher.png").exists())
        assertTrue(File(resDir, "mipmap-xxxhdpi/ic_launcher_round.png").exists())
        assertFalse(File(resDir, "mipmap-xxxhdpi/ic_launcher.webp").exists())
    }
}
