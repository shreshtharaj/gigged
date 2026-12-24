package com.gigged.media;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ObjectStorageServiceTest {
    @Test
    void sendsUploadsAndDeletesToConfiguredBucket() {
        S3Client s3Client = mock(S3Client.class);
        ObjectStorageService storage = new ObjectStorageService(s3Client, "gigged-media");

        storage.put("media/avatar.jpg", new byte[]{1, 2, 3}, "image/jpeg");
        storage.delete("media/avatar.jpg");

        ArgumentCaptor<PutObjectRequest> putRequest = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(putRequest.capture(), any(RequestBody.class));
        assertEquals("gigged-media", putRequest.getValue().bucket());
        assertEquals("media/avatar.jpg", putRequest.getValue().key());
        assertEquals("image/jpeg", putRequest.getValue().contentType());

        ArgumentCaptor<DeleteObjectRequest> deleteRequest = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(deleteRequest.capture());
        assertEquals("gigged-media", deleteRequest.getValue().bucket());
        assertEquals("media/avatar.jpg", deleteRequest.getValue().key());
    }

    @Test
    void rejectsUnsafeKeysWithoutCallingStorageProvider() {
        S3Client s3Client = mock(S3Client.class);
        ObjectStorageService storage = new ObjectStorageService(s3Client, "gigged-media");

        assertThrows(IllegalArgumentException.class, () -> storage.delete("media/../secret"));
        assertTrue(storage.isEnabled());
        verifyNoInteractions(s3Client);
    }
}
