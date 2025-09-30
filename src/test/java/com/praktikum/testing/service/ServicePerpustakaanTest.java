package com.praktikum.testing.service;

import com.praktikum.testing.model.Anggota;
import com.praktikum.testing.model.Buku;
import com.praktikum.testing.repository.RepositoryBuku;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
@DisplayName("Test Service Perpustakaan")
public class ServicePerpustakaanTest {

    @Mock
    private RepositoryBuku mockRepositoryBuku;

    @Mock
    private KalkulatorDenda mockKalkulatorDenda;

    private ServicePerpustakaan servicePerpustakaan;
    private Buku bukuTest;
    private Anggota anggotaTest;

    @BeforeEach
    void setUp() {
        servicePerpustakaan = new ServicePerpustakaan(mockRepositoryBuku, mockKalkulatorDenda);
        bukuTest = new Buku("1234567890", "Pemrograman Java", "John Doe", 5, 150000.0);
        anggotaTest = new Anggota("A001", "John Student", "john@student.ac.id",
                "081234567890", Anggota.TipeAnggota.MAHASISWA);
    }

    @Test
    @DisplayName("tambah buku berhasil ketika data valid dan buku belum ada")
    void testTambahBukuBerhasil() {
        // Arrange — Mock behavior
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.empty());
        when(mockRepositoryBuku.simpan(bukuTest)).thenReturn(true);

        // Act
        boolean hasil = servicePerpustakaan.tambahBuku(bukuTest);

        // Assert
        assertTrue(hasil, "Harus berhasil menambah buku baru");
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
        verify(mockRepositoryBuku).simpan(bukuTest);
    }

    @Test
    @DisplayName("tambah buku gagal karena buku sudah ada")
    void testTambahBukuGagalKarenaSudahAda() {
        // Arrange
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));

        // Act
        boolean hasil = servicePerpustakaan.tambahBuku(bukuTest);

        // Assert
        assertFalse(hasil, "Tidak boleh menambah buku yang sudah ada");
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
        verify(mockRepositoryBuku, never()).simpan(any(Buku.class));
    }

    @Test
    @DisplayName("tambah buku gagal ketika data tidak valid")
    void testTambahBukuGagalDataTidakValid() {
        // Arrange
        Buku bukuTidakValid = new Buku("123", "", "", 0, -100.0);

        // Act
        boolean hasil = servicePerpustakaan.tambahBuku(bukuTidakValid);

        // Assert
        assertFalse(hasil, "Tidak boleh menambah buku dengan data tidak valid");
        verifyNoInteractions(mockRepositoryBuku);
    }

    @Test
    @DisplayName("Hapus buku berhasil ketika tidak ada yang dipinjam")
    void testHapusBukuBerhasil() {
        // Arrange
        bukuTest.setJumlahTersedia(5); // Semua tersedia
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));
        when(mockRepositoryBuku.hapus("1234567890")).thenReturn(true);

        // Act
        boolean hasil = servicePerpustakaan.hapusBuku("1234567890");

        // Assert
        assertTrue(hasil, "Harus berhasil menghapus buku");
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
        verify(mockRepositoryBuku).hapus("1234567890");
    }

    @Test
    @DisplayName("Hapus buku gagal ketika ada yang dipinjam")
    void testHapusBukuGagalAdaYangDipinjam() {
        // Arrange
        bukuTest.setJumlahTersedia(2); // Ada yang dipinjam (5 total -> 3 tersedia -> 2 untuk uji)
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));

        // Act
        boolean hasil = servicePerpustakaan.hapusBuku("1234567890");

        // Assert
        assertFalse(hasil, "Tidak boleh menghapus buku saat ada yang dipinjam");
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
        verify(mockRepositoryBuku, never()).hapus(anyString());
    }

    @Test
    @DisplayName("Cari buku by ISBN berhasil")
    void testCariBukuByIsbnBerhasil() {
        // Arrange
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));

        // Act
        Optional<Buku> hasil = servicePerpustakaan.cariBukuByIsbn("1234567890");

        // Assert
        assertTrue(hasil.isPresent(), "Harus ditemukan");
        assertEquals("Pemrograman Java", hasil.get().getJudul());
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
    }

    @Test
    @DisplayName("Cari buku by judul berhasil")
    void testCariBukuByJudul() {
        // Arrange
        List<Buku> daftarBuku = Arrays.asList(bukuTest);
        when(mockRepositoryBuku.cariByJudul("Java")).thenReturn(daftarBuku);

        // Act
        List<Buku> hasil = servicePerpustakaan.cariBukuByJudul("Java");

        // Assert
        assertEquals(1, hasil.size());
        assertEquals("Pemrograman Java", hasil.get(0).getJudul());
        verify(mockRepositoryBuku).cariByJudul("Java");
    }

    @Test
    @DisplayName("Pinjam buku berhasil ketika semua kondisi terpenuhi")
    void testPinjamBukuBerhasil() {
        // Arrange
        bukuTest.setJumlahTersedia(3);
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));
        when(mockRepositoryBuku.updateJumlahTersedia("1234567890", 2)).thenReturn(true);

        // Act
        boolean hasil = servicePerpustakaan.pinjamBuku("1234567890", anggotaTest);

        // Assert
        assertTrue(hasil, "Harus berhasil meminjam buku");
        assertTrue(anggotaTest.getIdBukuDipinjam().contains("1234567890"));
        verify(mockRepositoryBuku).updateJumlahTersedia(eq("1234567890"), eq(2));
    }

    @Test
    @DisplayName("Pinjam buku gagal: ketika buku tidak tersedia")
    void testPinjamBukuGagalTidakTersedia() {
        // Arrange
        bukuTest.setJumlahTersedia(0); // Tidak ada yang tersedia
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));

        // Act
        boolean hasil = servicePerpustakaan.pinjamBuku("1234567890", anggotaTest);

        // Assert
        assertFalse(hasil, "Harus gagal meminjam jika stok kosong");
        verify(mockRepositoryBuku, never()).updateJumlahTersedia(anyString(), anyInt());
    }

    @Test
    @DisplayName("Pinjam buku gagal: ketika anggota tidak aktif")
    void testPinjamBukuGagalAnggotaTidakAktif() {
        // Arrange
        anggotaTest.setAktif(false);

        // Act
        boolean hasil = servicePerpustakaan.pinjamBuku("1234567890", anggotaTest);

        // Assert
        assertFalse(hasil, "Anggota tidak aktif tidak boleh meminjam buku");
        verifyNoInteractions(mockRepositoryBuku);
    }

    @Test
    @DisplayName("Pinjam buku gagal: ketika sudah mencapai batas pinjam")
    void testPinjamBukuGagalKarenaBatas() {
        // Arrange (mahasiswa max 3)
        anggotaTest.tambahBukuDipinjam("1111111111");
        anggotaTest.tambahBukuDipinjam("2222222222");
        anggotaTest.tambahBukuDipinjam("3333333333");

        // Act
        boolean hasil = servicePerpustakaan.pinjamBuku("1234567890", anggotaTest);

        // Assert
        assertFalse(hasil, "Tidak boleh meminjam ketika batas pinjam tercapai");
        verifyNoInteractions(mockRepositoryBuku);
    }

    @Test
    @DisplayName("Kembalikan buku berhasil")
    void testKembalikanBukuBerhasil() {
        // Arrange
        anggotaTest.tambahBukuDipinjam("1234567890");
        bukuTest.setJumlahTersedia(2);
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));
        when(mockRepositoryBuku.updateJumlahTersedia("1234567890", 3)).thenReturn(true);

        // Act
        boolean hasil = servicePerpustakaan.kembalikanBuku("1234567890", anggotaTest);

        // Assert
        assertTrue(hasil, "Harus berhasil mengembalikan buku");
        assertFalse(anggotaTest.getIdBukuDipinjam().contains("1234567890"));
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
        verify(mockRepositoryBuku).updateJumlahTersedia("1234567890", 3);
    }

    @Test
    @DisplayName("Kembalikan buku gagal ketika anggota tidak meminjam buku tersebut")
    void testKembalikanBukuGagal() {
        // Act
        boolean hasil = servicePerpustakaan.kembalikanBuku("1234567890", anggotaTest);

        // Assert
        assertFalse(hasil, "Tidak boleh mengembalikan buku yang tidak dipinjam");
        verifyNoInteractions(mockRepositoryBuku);
    }

    @Test
    @DisplayName("Cek ketersediaan buku")
    void testBukuTersedia() {
        // Arrange — tersedia = 1
        bukuTest.setJumlahTersedia(1);
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));

        // Act & Assert
        boolean tersedia = servicePerpustakaan.bukuTersedia("1234567890");
        assertTrue(tersedia);

        // Arrange — Buku tidak tersedia
        bukuTest.setJumlahTersedia(0);

        // Act & Assert
        boolean kosong = servicePerpustakaan.bukuTersedia("1234567890");
        assertFalse(kosong);

        // Dipanggil dua kali di atas → verifikasi 2x
        verify(mockRepositoryBuku, times(2)).cariByIsbn("1234567890");
    }

    @Test
    @DisplayName("Get jumlah tersedia berhasil")
    void testGetJumlahTersediaBerhasil() {
        // Arrange
        bukuTest.setJumlahTersedia(3);
        when(mockRepositoryBuku.cariByIsbn("1234567890")).thenReturn(Optional.of(bukuTest));

        // Act
        int jumlah = servicePerpustakaan.getJumlahTersedia("1234567890");

        // Assert
        assertEquals(3, jumlah);
        verify(mockRepositoryBuku).cariByIsbn("1234567890");
    }

    @Test
    @DisplayName("Get jumlah tersedia untuk buku yang tidak ada")
    void testGetJumlahTersediaKetikaTidakAda() {
        // Arrange
        when(mockRepositoryBuku.cariByIsbn("9999999999")).thenReturn(Optional.empty());

        // Act
        int jumlah = servicePerpustakaan.getJumlahTersedia("9999999999");

        // Assert
        assertEquals(0, jumlah);
        verify(mockRepositoryBuku).cariByIsbn("9999999999");
    }
}
