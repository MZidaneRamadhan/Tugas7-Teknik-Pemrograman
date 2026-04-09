import java.util.ArrayList;
import java.util.List;

public class SumThread {
    // Jumlah thread pekerja yang akan dijalankan paralel.
    private static final int JUMLAH_THREAD = 4;
    // Batas atas penjumlahan (1 + 2 + ... + ANGKA_AKHIR).
    private static final int ANGKA_AKHIR = 1000;
    // Array untuk menyimpan hasil setiap thread sebelum diakumulasi. Digunakan untuk debugging atau keperluan lain.
    private static long[] hasilParsial = new long[JUMLAH_THREAD];
    // Variabel bersama yang akan menampung hasil akhir setelah semua thread selesai. Karena diakses banyak thread, perlu disinkronisasi.
    private static long totalAkhir = 0;

    private static class WorkerThread extends Thread {
        private final int threadId;
        private final int batasBawah;
        private final int batasAtas;

        /**
         * Konstruktor untuk membuat worker thread
         * Setiap thread memiliki ID, batas bawah, dan batas atas rentang angka yang
         * harus dijumlahkan.
         * 
         * Method run() :
         * 
         * Melakukan perulangan dari batasBawah hingga batasAtas (inklusif) untuk
         * menghitung jumlah parsial.
         * 
         * Menyimpan hasil ke hasilParsial[threadId].
         * Sinkronisasi : Karena beberapa thread akan mengakses dan memodifikasi
         * variabel totalAkhir secara bersamaan, kita gunakan synchronized
         * (SumThread.class). Blok ini memastikan hanya satu thread dalam satu waktu
         * yang boleh menambahkan jumlahParsial ke totalAkhir. Tanpa sinkronisasi, akan
         * terjadi race condition dan hasil bisa salah.
         */
        public WorkerThread(int id, int bawah, int atas) {
            this.threadId = id;
            this.batasBawah = bawah;
            this.batasAtas = atas;
        }

        @Override
        public void run() {
            long jumlahParsial = 0;
            for (int i = batasBawah; i <= batasAtas; i++) {
                jumlahParsial += i;
            }
            hasilParsial[threadId] = jumlahParsial;
            System.out.printf("Thread %d: partial result = %,d (range %d-%d)%n",
                    threadId + 1, jumlahParsial, batasBawah, batasAtas);

            // Sinkronisasi untuk mengakumulasi ke total akhir
            synchronized (SumThread.class) {
                totalAkhir += jumlahParsial;
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("=== PENJUMLAHAN PARALEL ===");
        System.out.printf("Jumlah Thread : %d%n", JUMLAH_THREAD);
        System.out.printf("Angka Akhir   : %,d%n", ANGKA_AKHIR);
        System.out.println();

        // ========== 1. PEMBAGIAN TUGAS ==========
        System.out.println("--- Pembagian Tugas ---");
        int chunkSize = ANGKA_AKHIR / JUMLAH_THREAD;
        List<WorkerThread> threads = new ArrayList<>();
        /**
         * Rentang dibagi merata sebisa mungkin.
         * 
         * Thread 0 → 1-250, Thread 1 → 251-500, Thread 2 → 501-750, Thread 3 →
         * 751-1000.
         * 
         * Thread terakhir (i == JUMLAH_THREAD-1) selalu diberi batas atas = ANGKA_AKHIR
         * untuk menjamin semua angka dijumlahkan, terutama jika ANGKA_AKHIR tidak habis
         * dibagi JUMLAH_THREAD.
         */
        for (int i = 0; i < JUMLAH_THREAD; i++) {
            int batasBawah = (i * chunkSize) + 1;
            int batasAtas = (i + 1) * chunkSize;
            if (i == JUMLAH_THREAD - 1) {
                batasAtas = ANGKA_AKHIR;
            }
            System.out.printf("Thread %d: menjumlahkan %d - %d%n", i + 1, batasBawah, batasAtas);
            WorkerThread worker = new WorkerThread(i, batasBawah, batasAtas);
            threads.add(worker);
        }
        // ========== 2. EKSEKUSI PARALEL & PENGUKURAN WAKTU ==========
        System.out.println("\n--- Eksekusi Paralel ---");
        long startTimeParallel = System.nanoTime();

        // Start semua thread
        for (WorkerThread t : threads) {
            t.start();
        }

        // Tunggu semua thread selesai
        try {
            for (WorkerThread t : threads) {
                t.join();
            }
        } catch (InterruptedException e) {
            System.err.println("Thread interrupted: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        long endTimeParallel = System.nanoTime();
        double durationParallel = (endTimeParallel - startTimeParallel) / 1_000_000.0; // milidetik

        // ========== 3. HASIL AKHIR ==========
        System.out.println("\n--- HASIL AKHIR (Paralel) ---");
        System.out.printf("Total: %,d%n", totalAkhir);
        System.out.printf("Waktu eksekusi paralel: %.3f ms%n", durationParallel);

        // ========== 4. VERIFIKASI DENGAN RUMUS ==========
        long hasilVerifikasi = ((long) ANGKA_AKHIR * (ANGKA_AKHIR + 1)) / 2;
        System.out.println("\n--- VERIFIKASI ---");
        System.out.printf("Hasil yang diharapkan (n*(n+1)/2): %d\n", hasilVerifikasi);

        if (totalAkhir == hasilVerifikasi) {
            System.out.println("Hasil BENAR! Perhitungan paralel berhasil.");
        } else {
            System.out.println("Hasil SALAH! Ada kesalahan dalam perhitungan.");
        }

        // ========== 5. PERBANDINGAN DENGAN SEQUENTIAL (TAMBAHAN) ==========
        System.out.println("\n--- PERBANDINGAN KINERJA ---");
        long startSeq = System.nanoTime();
        long sumSeq = 0;
        for (int i = 1; i <= ANGKA_AKHIR; i++) {
            sumSeq += i;
        }
        long endSeq = System.nanoTime();
        double durationSeq = (endSeq - startSeq) / 1_000_000.0;
        System.out.printf("Hasil sequential : %,d%n", sumSeq);
        System.out.printf("Waktu sequential : %.3f ms%n", durationSeq);
        System.out.printf("Waktu paralel    : %.3f ms%n", durationParallel);
        System.out.printf("Percepatan (speedup) : %.2f x%n", durationSeq / durationParallel);

        /*
         * Sequential: O(n)
         * Parallel: O(n/numThreads)
         */
    }
}