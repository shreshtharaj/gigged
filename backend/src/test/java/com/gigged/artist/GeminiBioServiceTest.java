package com.gigged.artist;

import com.gigged.artist.api.ArtistDtos;
import com.gigged.artist.service.GeminiBioService;
import com.gigged.common.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeminiBioServiceTest {
    @Test
    void reportsMissingServerKeyInsteadOfReturningAFakeDraft() {
        GeminiBioService service = new GeminiBioService(
                RestClient.builder(),
                "",
                "gemini-3.5-flash-lite"
        );
        ArtistDtos.BioGenerationRequest request = new ArtistDtos.BioGenerationRequest(
                "Mira Sen", "Singer", "Pune", List.of("Acoustic"), List.of("Vocals"));

        ApiException exception = assertThrows(ApiException.class, () -> service.generateBio(request));

        assertEquals("BIO_GENERATION_UNAVAILABLE", exception.getCode());
    }
}
