package id.skolla.demo

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudentSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun homeBannersSwipeAndOpenLocalPackages() {
        signIn()
        compose.onNodeWithContentDescription("Daftar Paket Belajar Skolla Sekarang").assertIsDisplayed()
        capture("reference-home")
        compose.onNodeWithContentDescription("Daftar Paket Belajar Skolla Sekarang").performClick()
        compose.onNodeWithText("Pilih akses materi dan tryout premium.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithContentDescription("Daftar Paket Belajar Skolla Sekarang").performTouchInput { swipeLeft() }
        compose.onNodeWithContentDescription("Pemuda Pemudi Fest 2021").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pemuda Pemudi Fest 2021").performClick()
        compose.onNodeWithText("Tryout & latihan").assertIsDisplayed()
    }
    @Test fun allFeaturesOpenInstantSetupAndKeepSelectedTargetsOnResult() {
        signIn()
        compose.onNodeWithContentDescription("Semua Fitur").performClick()
        compose.onNodeWithText("Semua Fitur").assertIsDisplayed()
        capture("semua-fitur")
        for (label in listOf("Minat & bakat", "Simulasi SNBP", "Kartu memori", "Lab sains", "Ajak teman")) {
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("Tryout Instan").performScrollTo().performClick()
        compose.onNodeWithText("IPS").performClick()
        compose.onNodeWithText("Pilih prodi kamu").performScrollTo().performClick()
        compose.onNodeWithText("Ilmu Komputer · Universitas Indonesia").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Ilmu Komputer").assertExists()
        compose.onNodeWithText("IPS").assertIsSelected()
        capture("tryout-instan")
        compose.onNodeWithText("Lanjutkan Tryout").performScrollTo().performClick()
        compose.onNodeWithText("Jurusan IPS").assertExists()
        compose.onNodeWithText("Mulai tryout").performScrollTo().performClick()
        compose.onNodeWithText("Kumpulkan tryout").performScrollTo().performClick()
        compose.onNodeWithText("Kumpulkan jawaban").performClick()
        compose.onNodeWithText("Target Tryout Instan").assertExists()
        compose.onNodeWithText("Ilmu Komputer · Universitas Indonesia").assertExists()
    }

    @Test fun everyFeatureTileOpensItsScreenAndReturnsToDirectory() {
        signIn()
        compose.onNodeWithContentDescription("Semua Fitur").performClick()
        val destinations = mapOf(
            "study" to "Pilih mata pelajaran",
            "search" to "Temukan materi dan kelas live",
            "bookmarks" to "Belum ada materi tersimpan",
            "live" to "Jadwal",
            "consult" to "Pemesanan saya",
            "exams" to "Tryout & latihan",
            "instant" to "Atur target tryout",
            "history" to "Kelas terdaftar",
            "ranking" to "Skor kamu belum tercatat",
            "university" to "Belum ada skor tryout",
            "interest" to "Kegiatan mana yang paling menarik bagimu?",
            "snbp" to "Pilihan program studi",
            "reports" to "Per mata pelajaran",
            "missions" to "Baca modul pertama",
            "leaderboard" to "Koin belajar kamu dan peserta demo.",
            "activities" to "Aktivitas belajar",
            "memory" to "Balik dua kartu",
            "lab" to "Rangkaian 2D",
            "profile" to "Ubah profil",
            "notices" to "Kotak masuk",
            "plans" to "Pilih akses materi dan tryout premium.",
            "referral" to "Kode undanganmu"
        )
        for ((route, marker) in destinations) {
            compose.onNodeWithTag("feature-$route").performScrollTo().performClick()
            compose.onNodeWithText(marker, substring = true).performScrollTo().assertIsDisplayed()
            capture("reference-feature-$route")
            compose.onNodeWithContentDescription("Kembali").performClick()
            compose.onNodeWithText("Semua Fitur").assertIsDisplayed()
        }
    }

    @Test fun referenceSubjectsHaveRealBiologyAndLiveHasInteractiveSchedule() {
        signIn()
        compose.onNodeWithTag("home-subject-biology").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("home-subject-chemistry").performScrollTo().assertIsDisplayed()
        capture("reference-subject-grid")
        compose.onNodeWithTag("home-subject-biology").performScrollTo().performClick()
        compose.onNodeWithText("Sel dan Kehidupan").performClick()
        compose.onNodeWithText("Modul", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Sel sebagai unit kehidupan").assertIsDisplayed()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithTag("nav-live").performClick()
        compose.onNodeWithText("Jadwal", substring = false).assertIsSelected()
        capture("reference-live-schedule")
        compose.onNodeWithContentDescription("Minggu berikutnya").performScrollTo().performClick()
        compose.onNodeWithText("Belum ada kelas di tanggal ini").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Minggu sebelumnya").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Pilih tanggal kelas").performScrollTo().performClick()
        compose.onNodeWithText("Batal").performClick()
        compose.onNodeWithText("Kelas", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Daftar ke kelas pilihanmu", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Bedah Soal Penalaran Matematika").performScrollTo().performClick()
        compose.onNodeWithText("Daftar kelas").performScrollTo().performClick()
        compose.onNodeWithText("Rekaman kelas").performScrollTo().assertIsDisplayed()
        capture("reference-live-room")
    }
    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureSkollaScreenshots") != "true") return
        compose.waitForIdle()
        val bitmap = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        val directory = checkNotNull(compose.activity.getExternalFilesDir("skolla-qa"))
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }


    @Test fun loginHasComfortableInsetsAndRegistrationWorks() {
        compose.onNodeWithTag("login-background-image", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("auth-card").assertIsDisplayed()
        val card = compose.onNodeWithTag("auth-card").getUnclippedBoundsInRoot()
        val email = compose.onNodeWithTag("auth-email").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue("Login card needs screen insets", card.left.value >= 20f)
        org.junit.Assert.assertTrue("Input needs card padding", email.left.value - card.left.value >= 18f)
        compose.onNodeWithText("Masuk", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Masukkan alamat email yang valid.").assertExists()
        compose.onNodeWithText("Belum punya akun? Daftar").performScrollTo().performClick()
        compose.onNodeWithTag("auth-name").performTextInput("Alya Putri")
        compose.onNodeWithTag("auth-email").performTextInput("alya@example.test")
        compose.onNodeWithTag("auth-password").performTextInput("belajar")
        compose.onNodeWithContentDescription("Tampilkan kata sandi").performClick()
        capture("login-register")
        compose.onNodeWithText("Daftar", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Mulai belajar").performScrollTo().assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Mulai belajar").performScrollTo().performClick()
        compose.onNodeWithText("Halo, Alya!").assertIsDisplayed()
        compose.waitUntil(timeoutMillis = 5_000) {
            var visible = true
            compose.runOnIdle {
                visible = androidx.core.view.ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
                    ?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true
            }
            !visible
        }
        compose.onNodeWithTag("nav-home").assertIsDisplayed()
        capture("login-home-spacing")
    }

    private fun signIn() {
        compose.onNodeWithText("Masuk sebagai demo").performScrollTo().performClick()
        compose.onNodeWithText("Mulai belajar").performScrollTo().performClick()
    }

    @Test fun demoAccountReadsModuleAndSubmitsTryout() {
        compose.onNodeWithText("Masuk sebagai demo").performScrollTo().performClick()
        compose.onNodeWithText("Mulai belajar").performScrollTo().performClick()
        compose.onNodeWithTag("home-subject-math").performScrollTo().performClick()
        compose.onNodeWithText("Pola Bilangan & Aljabar").performClick()
        compose.onNodeWithText("Modul", substring = false).performClick()
        compose.onNodeWithText("Mulai dari sebuah pola").assertIsDisplayed()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithText("Tryout", substring = false).performClick()
        compose.onNodeWithTag("exam-tryout-2").performClick()
        compose.onNodeWithText("Mulai tryout").performScrollTo().performClick()
        compose.onAllNodesWithText("Buka subtes").onFirst().performClick()
        compose.onNodeWithTag("answer-0").performScrollTo().performClick()
        compose.onNodeWithText("Tandai ragu-ragu").performScrollTo().performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Hapus tanda ragu-ragu").assertExists()
        compose.onNodeWithText("1 dijawab · 1 ragu-ragu").assertExists()
        compose.onNodeWithText("Kumpulkan", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Kumpulkan jawaban").performClick()
        compose.onNodeWithText("Hasil pengerjaan").assertIsDisplayed()
    }
}
