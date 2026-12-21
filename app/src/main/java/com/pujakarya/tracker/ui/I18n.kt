package com.pujakarya.tracker.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * English / Bahasa Indonesia. English text is the key; [ID] holds the Indonesian.
 * [lang] is Compose state, so switching it redraws every screen at once.
 * Templates use {0}, {1}… for values. Values stored in the Sheet (platforms, categories) stay in English.
 */
object I18n {
    var lang by mutableStateOf("en")

    val isIndonesian get() = lang == "id"
    val locale: Locale get() = if (isIndonesian) Locale.forLanguageTag("id-ID") else Locale.ENGLISH

    /** Translations that come from the Sheet at runtime (topic tags). They win over [ID], so admins can reword a tag. */
    var extra: Map<String, String> = emptyMap()

    fun t(en: String, vararg args: Any?): String {
        var s = if (isIndonesian) extra[en] ?: ID[en] ?: en else EN[en] ?: en
        args.forEachIndexed { i, a -> s = s.replace("{$i}", a.toString()) }
        return s
    }

    /**
     * English display for values stored in the Sheet in sentence case, so chips and badges show every word capitalized
     * without rewriting old rows.
     */
    private val EN = mapOf(
        "Offline event" to "Offline Event", "In production" to "In Production",
        "Holiday" to "National Holiday", "Retail moment" to "National Day", "Twin date" to "Shopping Promo",
        "Shopping day" to "Shopping Promo", "Client date" to "Client Date",
    )

    private val ID = mapOf(
        // Navigation & common
        "Home" to "Beranda", "Content" to "Konten", "Ideas" to "Ide", "References" to "Referensi", "Trends" to "Tren",
        "Settings" to "Pengaturan", "Back" to "Kembali", "Refresh" to "Muat ulang", "Save" to "Simpan", "Cancel" to "Batal",
        "OK" to "OK", "Retry" to "Coba lagi", "Remove" to "Hapus", "Optional" to "Opsional", "Untitled" to "Tanpa judul",
        "Today" to "Hari Ini", "Previous day" to "Hari sebelumnya", "Next day" to "Hari berikutnya", "Pick a date" to "Pilih tanggal",
        "Saving…" to "Menyimpan…", "Saving record…" to "Menyimpan catatan…", "Could not load" to "Gagal memuat",
        "Could not save" to "Gagal menyimpan", "Update" to "Perbarui", "Later" to "Nanti", "Title" to "Judul", "Notes" to "Catatan",
        "Tags" to "Tag", "Type" to "Jenis", "Category" to "Kategori", "Link" to "Tautan", "Files" to "File", "Platform" to "Platform",
        "Platforms" to "Platform", "Format" to "Format", "Where" to "Di mana", "Momentum" to "Momentum", "New" to "Baru",
        "Approved" to "Disetujui", "No metrics" to "Belum ada metrik", "Saved to {0}" to "Tersimpan di {0}",
        "Uploading {0} of {1}" to "Mengunggah {0} dari {1}", "{0} file" to "{0} file", "{0} files" to "{0} file",

        // Choices shown on chips
        "Long-form" to "Long-form", "Short-form" to "Short-form", "Program" to "Program", "Offline event" to "Acara Offline",
        "Carousel / Post" to "Carousel / Post", "Story" to "Story", "Live" to "Live", "Article" to "Artikel",
        "Image" to "Gambar", "Video" to "Video", "Visual" to "Visual", "Copywriting" to "Copywriting", "Editing" to "Editing",
        "Music / Audio" to "Musik / Audio", "Campaign" to "Kampanye", "Event" to "Acara", "Other" to "Lainnya", "Others" to "Lainnya",
        "Tech" to "Teknologi", "Gadgets & Devices" to "Gadget & Perangkat", "Apps & Digital Services" to "Aplikasi & Layanan Digital",
        "Arts" to "Seni", "Lifestyle" to "Gaya Hidup", "Comedy" to "Komedi", "Travel" to "Travel",
        "Food" to "Kuliner", "Sports" to "Olahraga", "Rising" to "Naik", "Peaking" to "Puncak", "Fading" to "Meredup",
        "Website" to "Situs web",

        // Sign-in & account
        "Content records, references, ideas and daily trends, in one place for the team." to "Catatan konten, referensi, ide, dan tren harian, di satu tempat untuk tim.",
        "Employee ID or email" to "ID karyawan atau email", "Password" to "Kata sandi", "Show password" to "Tampilkan kata sandi",
        "Hide password" to "Sembunyikan kata sandi", "Sign in" to "Masuk", "or" to "atau", "Sign in with Google" to "Masuk dengan Google",
        "Connection settings" to "Pengaturan koneksi", "Connecting to Google…" to "Menghubungkan ke Google…",
        "Checking your account…" to "Memeriksa akun Anda…", "Signing in…" to "Sedang masuk…", "Sign-in failed." to "Gagal masuk.",
        "Sign-in was cancelled." to "Proses masuk dibatalkan.", "Enter your employee ID and password." to "Masukkan ID karyawan dan kata sandi Anda.",
        "Google sign-in failed." to "Gagal masuk dengan Google.",
        "Google sign-in isn't set up for this app build yet (package name or SHA-1 mismatch). Use your employee ID for now, and tell the admin." to
            "Masuk dengan Google belum disiapkan untuk versi aplikasi ini (nama paket atau SHA-1 tidak cocok). Gunakan ID karyawan dulu, dan beri tahu admin.",
        "Wrong employee ID or password." to "ID karyawan atau kata sandi salah.",
        "This account is disabled. Ask an admin." to "Akun ini dinonaktifkan. Hubungi admin.",
        "Your session has expired. Please sign in again." to "Sesi Anda telah berakhir. Silakan masuk lagi.",
        "Please sign in." to "Silakan masuk.",
        "Sign out" to "Keluar", "Account" to "Akun", "Change password" to "Ubah kata sandi", "Set a password" to "Buat kata sandi",
        "Choose your password" to "Buat kata sandi Anda",
        "Welcome, {0}. Your admin gave you a starting password. Please replace it with one only you know." to
            "Selamat datang, {0}. Admin memberi Anda kata sandi awal. Silakan ganti dengan kata sandi yang hanya Anda ketahui.",
        "Starting password" to "Kata sandi awal", "Current password" to "Kata sandi saat ini", "New Password" to "Kata Sandi Baru",
        "Repeat New Password" to "Ulangi Kata Sandi Baru", "At least 8 characters" to "Minimal 8 karakter", "Save password" to "Simpan kata sandi",
        "Enter your current password." to "Masukkan kata sandi saat ini.", "Use at least 8 characters." to "Gunakan minimal 8 karakter.",
        "Choose a password different from the starting one." to "Pilih kata sandi yang berbeda dari kata sandi awal.",
        "The new passwords don't match." to "Kata sandi baru tidak sama.", "Password changed" to "Kata sandi diubah",
        "Could not change the password" to "Gagal mengubah kata sandi", "Your current password is wrong." to "Kata sandi saat ini salah.",

        // Home
        "Good morning" to "Selamat pagi", "Good afternoon" to "Selamat siang", "Good evening" to "Selamat sore", "Good night" to "Selamat malam",
        "A new version of the app is ready." to "Versi baru aplikasi sudah tersedia.",
        "Team Ideas Today" to "Ide Tim Hari Ini", "See who has reached the daily quota" to "Lihat siapa yang sudah memenuhi kuota harian",
        "Trends Today" to "Tren Hari Ini", "Ideas · 7 Days" to "Ide · 7 Hari", "Content This Month" to "Konten Bulan Ini",
        "References · 7 days" to "Referensi · 7 hari", "Quick add" to "Tambah cepat", "Log published content" to "Catat konten terbit",
        "Share a reference" to "Bagikan referensi", "Pitch an idea" to "Ajukan ide", "Log today's trend" to "Catat tren hari ini",
        "Spotted today" to "Ditemukan hari ini", "All trends" to "Semua tren",
        "No trends logged yet today. Be the first to share what you found." to "Belum ada tren hari ini. Jadilah yang pertama membagikan temuanmu.",

        // Quota & team
        "Today's ideas" to "Ide hari ini", "{0} of {1}" to "{0} dari {1}", "Add idea" to "Tambah ide",
        "Daily quota done. Extra ideas are always welcome." to "Kuota harian tercapai. Ide tambahan selalu diterima.",
        "{0} more to go today." to "{0} lagi untuk hari ini.", "Team ideas" to "Ide tim",
        "{0} of {1} reached the quota" to "{0} dari {1} sudah memenuhi kuota", "exempt" to "bebas kuota",
        "Open the Google Sheet" to "Buka Google Sheet", "Could not load the team overview" to "Gagal memuat ringkasan tim",
        "Idea saved" to "Ide tersimpan", "Idea saved. That's {0} of {1} today, quota done!" to "Ide tersimpan. {0} dari {1} hari ini, kuota tercapai!",
        "Idea saved. {0} today, beyond the quota." to "Ide tersimpan. {0} hari ini, melebihi kuota.",
        "Idea saved. {0} of {1} today." to "Ide tersimpan. {0} dari {1} hari ini.",
        "{0} of {1} ideas today" to "{0} dari {1} ide hari ini",
        "{0} more ideas to go before the day ends." to "{0} ide lagi sebelum hari berakhir.",
        "{0} of {1} ideas this week" to "{0} dari {1} ide minggu ini",
        "Submit {0} more ideas before Friday 19:00 WIB to complete this week." to "Kirim {0} ide lagi sebelum Jumat pukul 19.00 WIB untuk memenuhi target minggu ini.",
        "This week: {0} of {1}" to "Minggu ini: {0} dari {1}", "Due {0} WIB" to "Batas {0} WIB",
        "Weekly target done." to "Target mingguan tercapai.", "Week" to "Minggu", "Day" to "Hari",
        "Week until {0} WIB" to "Minggu hingga {0} WIB",
        "Daily quota: {0} ideas, weekly {1}. Reminders at 19:00 WIB daily and Friday 16:00 WIB." to
            "Kuota harian: {0} ide, mingguan {1}. Pengingat pukul 19.00 WIB setiap hari dan Jumat 16.00 WIB.",
        "Search ideas" to "Cari ide", "Clear" to "Hapus", "Filters" to "Filter", "Filters ({0})" to "Filter ({0})", "Status" to "Status",
        "Submitted by" to "Dikirim oleh", "Submitted between" to "Dikirim antara", "From" to "Dari", "To" to "Sampai",
        "Clear filters" to "Hapus filter", "{0} of {1} ideas" to "{0} dari {1} ide", "No matches" to "Tidak ada yang cocok",
        "Try other words or clear the filters." to "Coba kata lain atau hapus filter.", "Note: {0}" to "Catatan: {0}",
        "{0} by {1} on {2}" to "{0} oleh {1} pada {2}", "Published from this idea" to "Konten dari ide ini",
        "No content is linked yet. When it goes live, log it from here." to "Belum ada konten yang terhubung. Saat sudah tayang, catat dari sini.",
        "Log content from this idea" to "Catat konten dari ide ini", "Move to" to "Pindahkan ke",
        "Reason (Shown to the Submitter)" to "Alasan (Ditampilkan ke Pengirim)", "Set status: {0}" to "Atur status: {0}",
        "In production" to "Dalam Produksi", "Published" to "Terbit", "Rejected" to "Ditolak", "Status updated: {0}" to "Status diperbarui: {0}",
        "Topics" to "Topik", "Target Audience" to "Target audiens", "Event Date" to "Tanggal acara", "Location" to "Lokasi",
        "Estimated Budget" to "Perkiraan anggaran", "From idea" to "Dari ide", "Link to an idea (optional)" to "Hubungkan ke ide (opsional)",
        "Idea: {0}" to "Ide: {0}", "Pick the idea this content came from" to "Pilih ide asal konten ini", "None" to "Tidak ada",
        "Only admins can change an idea status." to "Hanya admin yang dapat mengubah status ide.",
        "Only Super Admins can approve or reject ideas." to "Hanya Super Admin yang dapat menyetujui atau menolak ide.",
        "Theme" to "Tema", "Dark" to "Gelap", "System" to "Sistem", "Font" to "Huruf", "System font" to "Huruf sistem",
        "Uses the font chosen in your phone's settings." to "Memakai huruf yang dipilih di pengaturan ponsel Anda.",
        "Fraunces for titles, Garuda for text." to "Fraunces untuk judul, Garuda untuk teks.",
        "Your idea is good!" to "Idemu bagus!", "Let's see if we can make it~" to "Ayo kita lihat apakah bisa diwujudkan~",

        // Content
        "Published content, logged as company records." to "Konten yang sudah terbit, dicatat sebagai arsip perusahaan.",
        "Nothing logged yet" to "Belum ada catatan", "When a piece goes live, log it here so it becomes part of the company record." to
            "Saat konten tayang, catat di sini agar menjadi bagian dari arsip perusahaan.",
        "Log content" to "Catat konten", "Views" to "Tayangan", "Reach" to "Jangkauan", "Likes" to "Suka", "Comments" to "Komentar",
        "Shares" to "Dibagikan", "Saves" to "Disimpan", "Not found" to "Tidak ditemukan",
        "This record may have been removed from the sheet." to "Catatan ini mungkin sudah dihapus dari sheet.",
        "Program: {0}" to "Program: {0}", "Logged by {0} on {1}" to "Dicatat oleh {0} pada {1}", "Open post" to "Buka postingan",
        "Update metrics" to "Perbarui metrik", "Performance history" to "Riwayat performa",
        "No metrics yet. Tap Update metrics after checking the platform's insights." to "Belum ada metrik. Ketuk Perbarui metrik setelah melihat insight platform.",
        "As of {0}" to "Per {0}", "Watch time: {0}" to "Waktu tonton: {0}", "by {0}" to "oleh {0}",
        "Record a piece that has been published on one of our channels." to "Catat konten yang sudah terbit di salah satu kanal kita.",
        "Publish Date" to "Tanggal Terbit", "Link to a Post" to "Tautan ke Postingan", "Program/Campaign" to "Program/Kampanye",
        "Add a title, platform and format." to "Isi judul, platform, dan format.", "Save record" to "Simpan catatan",
        "Copy the numbers from the platform's insights. Each update is kept as history, so you can log the same post again next week." to
            "Salin angka dari insight platform. Setiap pembaruan disimpan sebagai riwayat, jadi Anda bisa mencatat postingan yang sama minggu depan.",
        "Numbers As Of" to "Angka per Tanggal", "Watch Time/Avg. View Duration" to "Waktu Tonton/Rata-rata Durasi Tonton",
        "e.g. 1,240 h or 0:38 avg" to "mis. 1.240 jam atau rata-rata 0:38", "Save metrics" to "Simpan metrik",
        "Team Finds" to "Temuan Tim", "Inspiration" to "Inspirasi", "Indonesia" to "Indonesia", "World" to "Dunia",
        "Google Trends" to "Google Trends", "Google News" to "Google News", "YouTube" to "YouTube", "Wikipedia" to "Wikipedia",
        "Fresh from Google Trends, Google News, YouTube and Wikipedia. Spot something we could ride? Save it as a trend." to
            "Langsung dari Google Trends, Google News, YouTube, dan Wikipedia. Ada yang bisa kita ramein? Simpan sebagai tren.",
        "Updated {0} WIB" to "Diperbarui {0} WIB", "Save as trend" to "Simpan sebagai tren", "Our angle: {0}" to "Sudut kita: {0}",
        "Nothing here yet" to "Belum ada apa-apa", "The feed refreshes every few hours. Pull it again in a bit." to "Feed diperbarui setiap beberapa jam. Coba muat ulang nanti.",
        "Photo removed." to "Foto dihapus.", "Photo updated." to "Foto diperbarui.", "Could not save the photo." to "Foto tidak bisa disimpan.",
        "Profile Photo" to "Foto Profil", "Change Photo" to "Ganti Foto", "Add Photo" to "Tambah Foto", "Remove Photo" to "Hapus Foto",
        "Tap your photo to change it." to "Ketuk foto untuk menggantinya.",
        "Drive file" to "File Drive", "Open link" to "Buka tautan", "+{0} more" to "+{0} lagi",
        "Fill from screenshot" to "Isi dari tangkapan layar", "Reading screenshot…" to "Membaca tangkapan layar…",
        "No numbers found. Try a screenshot of the insights page, or type them in." to "Angka tidak ditemukan. Coba tangkapan layar halaman insight, atau ketik manual.",
        "Filled {0} of 7 boxes from the screenshot. Check them before saving." to "{0} dari 7 kolom terisi dari tangkapan layar. Periksa dulu sebelum menyimpan.",
        "Couldn't read that image: {0}" to "Gambar tidak bisa dibaca: {0}",

        // Ideas
        "Long-form, short-form, programs and offline events." to "Long-form, short-form, program, dan acara offline.",
        "No ideas yet" to "Belum ada ide", "Every program starts as a rough thought. Share yours." to "Setiap program berawal dari ide kasar. Bagikan idemu.",
        "Topics: {0}" to "Topik: {0}", "What kind of idea?" to "Jenis ide apa?", "Working Title" to "Judul Sementara", "The Idea" to "Idenya",
        "Hook, format, why our audience will care" to "Hook, format, kenapa audiens kita akan peduli",
        "Topics (tick all that fit)" to "Topik (centang semua yang sesuai)", "Other Topics" to "Topik Lain",
        "Type your own, comma separated" to "Tulis sendiri, pisahkan dengan koma", "Target Audience" to "Target Audiens",
        "Reference Links" to "Tautan Referensi", "One link per line, optional" to "Satu tautan per baris, opsional",
        "Program details" to "Detail program", "Event details" to "Detail acara", "Target start date" to "Target tanggal mulai",
        "Proposed date" to "Usulan tanggal", "Location/Venue" to "Lokasi/Tempat", "Estimated Budget (IDR)" to "Perkiraan Anggaran (IDR)",
        "Pick a kind of idea and add a title and description." to "Pilih jenis ide, lalu isi judul dan deskripsi.",
        "Submit idea" to "Kirim ide", "Upload & submit idea" to "Unggah & kirim ide",
        "Select ideas" to "Pilih ide", "Confirm" to "Konfirmasi", "Confirm ({0})" to "Konfirmasi ({0})",
        "{0} selected" to "{0} dipilih", "Approved by {0}" to "Disetujui oleh {0}",
        "{0} idea(s) approved. Submitters will be notified." to "{0} ide disetujui. Pengirim akan mendapat notifikasi.",
        "Long-press or tick ideas, then Confirm to approve them." to "Tekan lama atau centang ide, lalu Konfirmasi untuk menyetujuinya.",
        "Only Super Admins can approve ideas." to "Hanya Super Admin yang dapat menyetujui ide.",

        // References
        "Links, images and videos the team found inspiring." to "Tautan, gambar, dan video yang menginspirasi tim.",
        "No references yet" to "Belum ada referensi", "Saw something good? Share the link, or upload the image or video." to
            "Menemukan sesuatu yang bagus? Bagikan tautannya, atau unggah gambar atau videonya.",
        "Optional when you upload files" to "Opsional jika Anda mengunggah file", "What is it, in a few words" to "Apa ini, dalam beberapa kata",
        "comma separated, e.g. ramadan, b-roll, hook" to "pisahkan dengan koma, mis. ramadan, b-roll, hook",
        "What makes it interesting?" to "Apa yang bikin menarik?", "Choose at least one file or add a link." to "Pilih minimal satu file atau tambahkan tautan.",
        "Add the link." to "Tambahkan tautannya.", "Upload & save" to "Unggah & simpan", "Save reference" to "Simpan referensi",
        "Attach Image" to "Lampirkan Gambar", "Attach Video" to "Lampirkan Video", "Attach Image or Video" to "Lampirkan Gambar atau Video",
        " (max. {0}MB)" to " (maks. {0}MB)", "Clear {0} selected" to "Hapus {0} pilihan",
        "{0} file(s) over {1} MB were left out." to "{0} file melebihi {1} MB dan tidak disertakan.",
        "Save to PUJAKARYA" to "Simpan ke PUJAKARYA", "Save {0} file(s) as…" to "Simpan {0} file sebagai…", "Save this link as…" to "Simpan tautan ini sebagai…",
        "Reference" to "Referensi", "Trend I spotted" to "Tren yang saya temukan",

        // Trends
        "What the team is spotting, day by day." to "Temuan tim, hari demi hari.", "Hot this week" to "Populer minggu ini",
        "Counted from topics and tags logged in the last 7 days." to "Dihitung dari topik dan tag yang dicatat 7 hari terakhir.",
        "Quiet day" to "Hari yang sepi", "No trends were logged for this date." to "Tidak ada tren yang dicatat pada tanggal ini.",
        "Log a trend" to "Catat tren", "Why: {0}" to "Alasan: {0}",
        "Something blowing up on your feed today? A sound, format, meme, topic or challenge." to "Ada yang lagi ramai di feed-mu hari ini? Sound, format, meme, topik, atau challenge.",
        "Spotted On" to "Ditemukan Pada", "Trend/Topic" to "Tren/Topik", "e.g. \"POV: anak kos\" audio" to "mis. audio \"POV: anak kos\"",
        "Example Link" to "Contoh Tautan", "What's Happening" to "Apa yang Terjadi", "How could we ride this wave?" to "Gimana kita bisa ikut ramein?",
        "Your wildest take: a hook, a collab, a format twist…" to "Ide liarmu: hook, kolaborasi, twist format…",
        "comma separated, e.g. audio, meme, ramadan" to "pisahkan dengan koma, mis. audio, meme, ramadan",
        "Add the trend and where you saw it." to "Isi trennya dan di mana Anda melihatnya.", "Save trend" to "Simpan tren",

        // Settings
        "Connection" to "Koneksi",
        "The PUJAKARYA backend (Google Apps Script) URL, ending in /exec. Release builds already include it, so most people never need to change this." to
            "URL backend PUJAKARYA (Google Apps Script), berakhiran /exec. Versi rilis sudah menyertakannya, jadi umumnya tidak perlu diubah.",
        "Backend URL" to "URL Backend", "Test" to "Uji", "Use the built-in URL" to "Gunakan URL bawaan",
        "Connected to the PUJAKARYA backend" to "Terhubung ke backend PUJAKARYA", "Could not reach the backend" to "Tidak dapat menghubungi backend",
        "Super Admin: not required to submit daily ideas." to "Super Admin: tidak wajib mengirim ide harian.",
        "Daily quota: {0} ideas. You'll get a reminder at 19:00 if you're short." to "Kuota harian: {0} ide. Anda akan diingatkan pukul 19.00 jika belum tercapai.",
        "App updates" to "Pembaruan aplikasi", "Version {0}" to "Versi {0}", "Checking GitHub for a newer version…" to "Memeriksa versi terbaru di GitHub…",
        "You're on the latest version." to "Anda sudah memakai versi terbaru.", "You're on the latest version ({0})" to "Anda sudah memakai versi terbaru ({0})",
        "Version {0} is available." to "Versi {0} tersedia.", "Downloading {0}… {1}%" to "Mengunduh {0}… {1}%",
        "Version {0} is downloaded and ready to install." to "Versi {0} sudah diunduh dan siap dipasang.", "Check for updates" to "Periksa pembaruan",
        "Could not check for updates" to "Gagal memeriksa pembaruan", "Download failed" to "Unduhan gagal", "About" to "Tentang",
        "Language" to "Bahasa", "Text size" to "Ukuran teks", "Smallest" to "Terkecil", "Small" to "Kecil", "Default" to "Standar",
        "Large" to "Besar", "Larger" to "Lebih besar", "Largest" to "Terbesar",
        "The quick brown fox jumps over the lazy dog." to "Ide bagus lahir dari pengamatan yang sederhana.",
        "Background reminders" to "Pengingat di latar belakang",
        "Some phones (Xiaomi, Oppo, Vivo, Realme, Samsung) stop apps in the background. Allow PUJAKARYA to run so reminders and approvals arrive on time." to
            "Beberapa ponsel (Xiaomi, Oppo, Vivo, Realme, Samsung) menghentikan aplikasi di latar belakang. Izinkan PUJAKARYA berjalan agar pengingat dan persetujuan tiba tepat waktu.",
        "Allow background reminders" to "Izinkan pengingat di latar belakang", "Background reminders are allowed." to "Pengingat di latar belakang sudah diizinkan.",
        "Battery settings" to "Pengaturan baterai",
        "Typefaces: Fraunces (SIL Open Font License 1.1) for headings and Garuda by TLWG (GPL-2+ with font exception) for text. Source: github.com/{0}" to
            "Huruf: Fraunces (SIL Open Font License 1.1) untuk judul dan Garuda dari TLWG (GPL-2+ dengan pengecualian font) untuk teks. Sumber: github.com/{0}",

        // Updates
        "Version {0} is here" to "Versi {0} telah hadir", "You have {0}." to "Versi Anda {0}.", "Downloading… {0}%" to "Mengunduh… {0}%",
        "If Android asks, allow PUJAKARYA to install apps, then tap Install again." to "Jika Android meminta, izinkan PUJAKARYA memasang aplikasi, lalu ketuk Pasang lagi.",
        "Download" to "Unduh", "Install" to "Pasang", "Skip this version" to "Lewati versi ini",

        // Clients and editing
        "Client" to "Klien", "Client: {0}" to "Klien: {0}", "Edit" to "Ubah", "Save changes" to "Simpan perubahan",
        "Changes saved." to "Perubahan tersimpan.", "Nothing changed." to "Tidak ada yang berubah.",
        "Edited by {0} on {1}" to "Diubah oleh {0} pada {1}",
        "Edit content" to "Ubah konten", "Edit metrics" to "Ubah metrik", "Edit idea" to "Ubah ide",
        "Edit reference" to "Ubah referensi", "Edit trend" to "Ubah tren",
        "Attachments stay as they are." to "Lampiran tetap seperti semula.",
        "Uploaded files stay as they are." to "File yang sudah diunggah tetap seperti semula.",
        "Share with {0}" to "Bagikan ke {0}", "Stop sharing with {0}" to "Berhenti berbagi ke {0}",
        "Shared with {0} on {1}" to "Dibagikan ke {0} pada {1}", "Shared with the client." to "Sudah dibagikan ke klien.",
        "No longer shared." to "Tidak dibagikan lagi.",
        "Pick a client (Edit) to share this idea." to "Pilih klien (Ubah) supaya ide ini bisa dibagikan.",
        "Hi, {0}!" to "Halo, {0}!",
        "Your PUJAKARYA view for {0} lives on the web: results, insights, ideas and dates in one page." to
            "Tampilan PUJAKARYA untuk {0} ada di web: hasil, insight, ide, dan tanggal penting dalam satu halaman.",
        "Your client view lives on the web: results, insights, ideas and dates in one page." to
            "Tampilan klien Anda ada di web: hasil, insight, ide, dan tanggal penting dalam satu halaman.",
        "Open Client Portal" to "Buka Portal Klien",
        "This app is where the PUJAKARYA team works, so there's nothing to manage here." to
            "Aplikasi ini tempat tim PUJAKARYA bekerja, jadi tidak ada yang perlu Anda atur di sini.",

        // Team flow: Radar, Insights, Calendar, Clients
        "Radar" to "Radar", "Clients" to "Klien", "Insights" to "Insight", "Calendar" to "Kalender", "Saved" to "Tersimpan",
        "Tools" to "Alat Riset", "Insight" to "Insight", "Team Find" to "Temuan Tim", "Shared" to "Dibagikan",
        "Spot it, save it, make sense of it." to "Temukan, simpan, lalu pahami maknanya.",
        "Find Type" to "Jenis Temuan", "Competitor" to "Kompetitor", "Market" to "Pasar",
        "Saved reference" to "Referensi tersimpan", "Team find (trend)" to "Temuan tim (tren)",
        "Save a reference" to "Simpan referensi", "Nothing saved yet" to "Belum ada yang disimpan",
        "Saw something good? Share the link, or upload the image or video." to "Lihat sesuatu yang bagus? Bagikan tautannya, atau unggah gambar atau videonya.",
        "Turn into insight" to "Jadikan insight",
        "Fresh from Google Trends, Google News, YouTube and Wikipedia, plus news on each client's category and competitors. Spot something we could ride? Save it as a trend." to
            "Langsung dari Google Trends, Google News, YouTube, dan Wikipedia, plus berita kategori dan kompetitor tiap klien. Ada yang bisa kita tunggangi? Simpan sebagai tren.",
        "Write what people say, not who said it: no names, handles or phone numbers of members of the public." to
            "Tulis apa yang orang katakan, bukan siapa yang mengatakannya: tanpa nama, akun, atau nomor telepon warga.",
        // Insights
        "Write an insight" to "Tulis insight", "Edit insight" to "Ubah insight", "Save insight" to "Simpan insight",
        "No insights yet" to "Belum ada insight",
        "Seen a pattern in the finds? Write down what it means and how to test it." to "Melihat pola dari temuan? Tulis maknanya dan cara mengujinya.",
        "Turn what we spot into what it means. Every idea can point back to the insight behind it." to
            "Ubah apa yang kita temukan menjadi makna. Setiap ide bisa merujuk ke insight di baliknya.",
        "One clear takeaway, backed by what we saw. Good insights tell us what to try next." to
            "Satu kesimpulan jelas, didukung apa yang kita lihat. Insight yang baik memberi tahu apa yang perlu dicoba berikutnya.",
        "The Insight in One Line" to "Insight dalam Satu Kalimat", "Observed On" to "Diamati Pada", "What We Saw" to "Yang Kami Lihat",
        "Source Links" to "Tautan Sumber", "What It Means" to "Artinya", "Confidence" to "Keyakinan", "Test To Run" to "Uji yang Dijalankan",
        "How To Judge" to "Cara Menilai", "Low" to "Rendah", "Medium" to "Sedang", "High" to "Tinggi", "{0} Confidence" to "Keyakinan {0}",
        "e.g. Gen Z buys matcha for the aesthetic, not the taste" to "mis. Gen Z beli matcha demi estetika, bukan rasanya",
        "The evidence: posts, numbers, comments, news" to "Buktinya: unggahan, angka, komentar, berita",
        "One link per line" to "Satu tautan per baris", "Why it matters for the brand or the audience" to "Mengapa ini penting bagi brand atau audiens",
        "A small, quick way to check it" to "Cara kecil dan cepat untuk mengujinya",
        "e.g. Saves above 3% of reach in a week" to "mis. Simpan di atas 3% dari reach dalam seminggu",
        "comma separated, e.g. matcha, gen z" to "pisahkan dengan koma, mis. matcha, gen z",
        "Add the insight and what we saw." to "Isi insight dan apa yang kita lihat.",
        "Sources" to "Sumber", "Ideas from this insight" to "Ide dari insight ini", "No ideas point to this insight yet." to "Belum ada ide yang merujuk ke insight ini.",
        "Pitch an idea from this" to "Ajukan ide dari sini", "Insight Behind It" to "Insight di Baliknya", "Insight behind it: {0}" to "Insight di baliknya: {0}",
        "Pick a client (Edit) to share this {0}." to "Pilih klien (Ubah) supaya {0} ini bisa dibagikan.", "idea" to "ide", "insight" to "insight",
        // Calendar
        "National holidays, joint leave, paydays and shopping promos to plan around. Admins add a brand's own dates." to
            "Hari Libur Nasional, Cuti Bersama, Gajian, dan Promo Belanja untuk perencanaan. Admin bisa menambah tanggal khusus brand.",
        "Nothing coming up" to "Belum ada agenda",
        "Admins can add dates in the Sheet's Calendar tab, or here with Add a date." to "Admin bisa menambah tanggal di tab Calendar pada Sheet, atau di sini lewat Tambah tanggal.",
        "Add a date" to "Tambah tanggal", "Edit date" to "Ubah tanggal", "Add date" to "Tambah tanggal", "Moment" to "Momen",
        "Indonesian Name" to "Nama Indonesia", "Date" to "Tanggal", "End Date (Optional)" to "Tanggal Selesai (Opsional)", "One day only" to "Hanya satu hari",
        "Show in the calendar" to "Tampilkan di kalender",
        "Leave Client empty for a moment the whole team plans around; pick a client for a brand's own date." to
            "Kosongkan Klien untuk momen yang direncanakan seluruh tim; pilih klien untuk tanggal khusus brand.",
        "e.g. Store opening, Ramadan campaign" to "mis. Pembukaan toko, kampanye Ramadan",
        "Add the moment and a date (the end date can't be before it)." to "Isi momen dan tanggalnya (tanggal selesai tidak boleh sebelumnya).",
        "On Now" to "Sedang Berlangsung", "Tomorrow" to "Besok", "In {0} Days" to "{0} Hari Lagi",
        // Calendar types: stored in English, shown in Indonesian the way people here say them
        "National Holiday" to "Hari Libur Nasional", "Joint Leave" to "Cuti Bersama", "National Day" to "Hari Kebangsaan",
        "Shopping Promo" to "Promo Belanja", "Payday" to "Gajian", "Season" to "Momen Musiman",
        "Global Holiday" to "Hari Libur Internasional", "Global Day" to "Hari Internasional", "Client Date" to "Tanggal Klien",
        // Types used before December 2026, until the backend renames them
        "Holiday" to "Hari Libur Nasional", "Retail moment" to "Hari Kebangsaan", "Twin date" to "Promo Belanja",
        "Shopping day" to "Promo Belanja", "Client date" to "Tanggal Klien",
        // Tools and Claude
        "Free, official sources set to Indonesia. Tap to open in the browser or the app." to
            "Sumber resmi dan gratis, diatur ke Indonesia. Ketuk untuk membuka di browser atau aplikasinya.",
        "For {0}" to "Untuk {0}", "Everyone" to "Semua", "Claude" to "Claude",
        "Ads running now on Facebook and Instagram in Indonesia" to "Iklan yang sedang tayang di Facebook dan Instagram di Indonesia",
        "Best-performing TikTok ads in Indonesia (Creative Center)" to "Iklan TikTok dengan performa terbaik di Indonesia (Creative Center)",
        "What Indonesia is searching for right now" to "Apa yang sedang dicari orang Indonesia saat ini",
        "Check that a food, drug or cosmetic is registered with BPOM" to "Cek apakah makanan, obat, atau kosmetik terdaftar di BPOM",
        "Look up a producer's halal certificate (BPJPH)" to "Cari sertifikat halal produsen (BPJPH)",
        "Check a phone, laptop or other tech product's local content (TKDN) certificate at Kemenperin" to
            "Cek sertifikat Tingkat Komponen Dalam Negeri (TKDN) ponsel, laptop, dan produk teknologi lain di Kemenperin",
        "Check that a phone or device is certified by SDPPI (Komdigi); new models often show up here before launch" to
            "Cek sertifikasi ponsel atau perangkat di SDPPI (Komdigi); model baru sering muncul di sini sebelum rilis",
        "Search {0}'s products by brand or company name (Kemenperin)" to "Cari produk {0} lewat nama brand atau perusahaan (Kemenperin)",
        "Search {0}'s devices by brand; new models often show up before launch (SDPPI)" to
            "Cari perangkat {0} lewat nama brand; model baru sering muncul sebelum rilis (SDPPI)",
        "{0} Ads" to "Iklan {0}", "What {0} runs on Facebook and Instagram" to "Iklan {0} di Facebook dan Instagram",
        "Competitor ads in the Meta Ad Library" to "Iklan kompetitor di Meta Ad Library", "Search Interest" to "Minat Pencarian",
        "{0} against its competitors on Google Trends Indonesia" to "{0} dibandingkan kompetitornya di Google Trends Indonesia",
        "{0} News" to "Berita {0}", "Google News Indonesia" to "Google News Indonesia", "Halal Check" to "Cek Halal",
        "Halal certificates under {0} (BPJPH)" to "Sertifikat halal atas nama {0} (BPJPH)",
        "Copy {0} for Claude" to "Salin {0} untuk Claude", "Copy market finds for Claude" to "Salin temuan pasar untuk Claude",
        "Insights, finds, ideas, results and dates for this client, ready to paste" to "Insight, temuan, ide, hasil, dan tanggal klien ini, siap ditempel",
        "Untagged insights, finds and what's trending in Indonesia, ready to paste" to "Insight dan temuan tanpa klien, plus yang sedang tren di Indonesia, siap ditempel",
        "Copy for Claude" to "Salin untuk Claude", "Send" to "Kirim", "Send to Claude" to "Kirim ke Claude",
        "Copied. Paste it into Claude." to "Tersalin. Tempel ke Claude.",
        "Packs this client's insights, finds, ideas, results and dates as text to paste into Claude." to
            "Mengemas insight, temuan, ide, hasil, dan tanggal klien ini menjadi teks untuk ditempel ke Claude.",
        // Clients
        "Each brand's finds, ideas, results and dates in one place." to "Temuan, ide, hasil, dan tanggal tiap brand di satu tempat.",
        "No clients yet" to "Belum ada klien", "Add a client" to "Tambah klien", "Edit client" to "Ubah klien", "Add client" to "Tambah klien",
        "Add the brands you work for. Records can then be tagged to a client." to "Tambahkan brand yang Anda tangani. Catatan lalu bisa ditandai ke klien.",
        "A Super Admin adds clients in the app or in the Sheet's Clients tab." to "Super Admin menambah klien di aplikasi atau di tab Clients pada Sheet.",
        "No category yet" to "Belum ada kategori", "{0} posts · {1} ideas · {2} insights" to "{0} konten · {1} ide · {2} insight", "Paused" to "Dijeda",
        "Can sign in to the client view: {0}" to "Bisa masuk ke tampilan klien: {0}",
        "Results" to "Hasil", "Posts" to "Konten", "Engagement rate" to "Engagement rate", "Best posts" to "Konten terbaik",
        "No published content is tagged to this client yet." to "Belum ada konten terbit yang ditandai ke klien ini.",
        "From the latest numbers of {0} of {1} posts. Engagement rate = likes, comments, shares and saves over reach." to
            "Dari angka terbaru {0} dari {1} konten. Engagement rate = like, komentar, share, dan simpan dibagi reach.",
        "Coming up" to "Segera", "No insights for this client yet." to "Belum ada insight untuk klien ini.",
        "No ideas for this client yet." to "Belum ada ide untuk klien ini.", "Latest finds" to "Temuan terbaru", "In the news" to "Di berita",
        "Research" to "Riset", "Competitors" to "Kompetitor", "Priority Channels" to "Kanal Prioritas", "Regions" to "Wilayah",
        "Brand Name" to "Nama Brand", "A client with this name already exists." to "Klien dengan nama ini sudah ada.",
        "e.g. Coffee shop, Skincare" to "mis. Kedai kopi, Skincare", "Brand names, comma separated" to "Nama brand, pisahkan dengan koma",
        "e.g. Jabodetabek, Surabaya" to "mis. Jabodetabek, Surabaya", "Contact Emails" to "Email Kontak",
        "Google emails that may sign in to this client's view, comma separated" to "Email Google yang boleh masuk ke tampilan klien ini, pisahkan dengan koma",
        "Internal: clients never see this" to "Internal: klien tidak pernah melihat ini",
        "Active (can sign in, shows on forms)" to "Aktif (bisa masuk, muncul di formulir)", "Give the client a name." to "Beri nama klien.",
        "The name is what records use, so it stays as it is. Rename it in the Sheet if you must, and update the records' Client column too." to
            "Nama inilah yang dipakai catatan, jadi tidak diubah di sini. Jika perlu, ganti di Sheet dan perbarui kolom Client pada catatannya juga.",
        // Today
        "New for clients" to "Baru untuk klien", "Insights · 7 Days" to "Insight · 7 Hari", "Research Tools" to "Alat Riset",
        "{0} idea is waiting for you" to "{0} ide menunggu Anda", "{0} ideas are waiting for you" to "{0} ide menunggu Anda",
        "Tick the good ones in Ideas and tap Confirm" to "Centang yang bagus di Ide lalu ketuk Konfirmasi",
    )
}

/** Shorthand used across the UI. */
fun t(en: String, vararg args: Any?): String = I18n.t(en, *args)
