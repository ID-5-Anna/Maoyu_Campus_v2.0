package com.campus.cats;

import com.campus.cats.entity.CatPhoto;
import com.campus.cats.repository.CatPhotoRepository;
import com.campus.cats.service.CatPhotoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PhotoFileDeletionTests {
    @TempDir Path root;
    private CatPhotoService service(CatPhotoRepository repository) {
        var service = new CatPhotoService();
        ReflectionTestUtils.setField(service, "photoRepository", repository);
        ReflectionTestUtils.setField(service, "uploadPath", root.toString());
        return service;
    }
    @Test void uploadedFileIsRemovedOnlyAfterCommit() throws Exception {
        String filename = UUID.randomUUID() + ".jpg";
        Path file = Files.write(root.resolve(filename), new byte[]{1, 2, 3});
        var repository = mock(CatPhotoRepository.class);
        var photo = new CatPhoto(null, "/uploads/" + filename, "test");
        when(repository.findById(42L)).thenReturn(Optional.of(photo));
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertTrue(service(repository).deletePhoto(42L));
            assertTrue(Files.exists(file));
            verify(repository).delete(photo);
            TransactionSynchronizationManager.getSynchronizations().forEach(callback -> callback.afterCommit());
            assertFalse(Files.exists(file));
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
    }
    @Test void rollbackPreservesFileAndUnsafePathsAreNeverDeleted() throws Exception {
        String filename = UUID.randomUUID() + ".jpg";
        Path file = Files.write(root.resolve(filename), new byte[]{1});
        var repository = mock(CatPhotoRepository.class);
        when(repository.findById(42L)).thenReturn(Optional.of(new CatPhoto(null, "/uploads/" + filename, "test")));
        TransactionSynchronizationManager.initSynchronization();
        try {
            service(repository).deletePhoto(42L);
            TransactionSynchronizationManager.getSynchronizations().forEach(callback -> callback.afterCompletion(1));
            assertTrue(Files.exists(file));
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
        when(repository.findById(43L)).thenReturn(Optional.of(new CatPhoto(null, "/uploads/../" + filename, "test")));
        assertTrue(service(repository).deletePhoto(43L));
        assertTrue(Files.exists(file));
    }
    @Test void missingFileDoesNotPreventDeletingItsRecord() {
        var repository = mock(CatPhotoRepository.class);
        var photo = new CatPhoto(null, "/uploads/" + UUID.randomUUID() + ".png", "test");
        when(repository.findById(42L)).thenReturn(Optional.of(photo));
        assertTrue(service(repository).deletePhoto(42L));
        verify(repository).delete(photo);
        assertFalse(service(repository).deletePhoto(99L));
    }
}
