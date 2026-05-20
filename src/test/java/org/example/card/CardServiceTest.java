package org.example.card;

import org.example.crypto.CryptoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CardServiceTest {

    private CardRepository repository;
    private CryptoService cryptoService;
    private CardService service;

    @BeforeEach
    void setUp() {
        repository = mock(CardRepository.class);
        cryptoService = mock(CryptoService.class);
        service = new CardService(repository, cryptoService);
    }

    @Test
    void upsertCard_insertsWhenNotExists_andReturnsNewId() {
        when(repository.findByNumberHash(anyString())).thenReturn(Optional.empty());
        when(cryptoService.encryptToBase64(anyString())).thenReturn("enc");

        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        when(repository.save(cardCaptor.capture())).thenAnswer(inv -> {
            Card c = cardCaptor.getValue();
            c.setId(UUID.randomUUID());
            return c;
        });

        UUID id = service.upsertCard("4111 1111 1111 1111");
        assertNotNull(id);
        // ensure number was normalized (spaces removed) before encryption
        verify(cryptoService).encryptToBase64("4111111111111111");
        Card saved = cardCaptor.getValue();
        assertEquals("enc", saved.getNumberEncrypted());
        assertNotNull(saved.getNumberHash());
        assertEquals(64, saved.getNumberHash().length());
        verify(repository, times(1)).save(any(Card.class));
    }

    @Test
    void upsertCard_returnsExistingIdWhenFound() {
        UUID existingId = UUID.randomUUID();
        Card existing = new Card("enc", "hash");
        existing.setId(existingId);
        when(repository.findByNumberHash(anyString())).thenReturn(Optional.of(existing));

        UUID id = service.upsertCard(" 5555 5555 5555 4444 ");
        assertEquals(existingId, id);
        verify(repository, never()).save(any());
    }

    @Test
    void findByNumber_returnsIdWhenPresent() {
        UUID existingId = UUID.randomUUID();
        Card existing = new Card("enc", "hash");
        existing.setId(existingId);
        when(repository.findByNumberHash(anyString())).thenReturn(Optional.of(existing));

        Optional<UUID> result = service.findByNumber("4000 0000 0000 0002");
        assertTrue(result.isPresent());
        assertEquals(existingId, result.get());
    }

    @Test
    void findByNumber_returnsEmptyWhenAbsent() {
        when(repository.findByNumberHash(anyString())).thenReturn(Optional.empty());
        Optional<UUID> result = service.findByNumber("4000000000000002");
        assertTrue(result.isEmpty());
    }

    @Test
    void uploadFromTxt_parsesUniqueNumbers_countsTotals_andInsertsOnlyNewOnes() throws IOException {
        String content = String.join("\n",
                "Some text 4111 1111 1111 1111 and more",
                "Another line with 4111111111111111 and 5555 5555 5555 4444",
                "Duplicate 555555555554444 again and junk 123",
                "Short 12 should be ignored 6011 0009 9013 9424");
        MockMultipartFile file = new MockMultipartFile(
                "file", "cards.txt", "text/plain", content.getBytes(StandardCharsets.UTF_8));

        // Simulate: 4111... exists, others are new
        when(repository.findByNumberHash(anyString()))
                .thenReturn(Optional.of(new Card("enc1", "h1")))  // for 4111...
                .thenReturn(Optional.empty())                       // for 5555...
                .thenReturn(Optional.empty())                       // de-dup won't call twice
                .thenReturn(Optional.empty());                      // for 6011...
        when(cryptoService.encryptToBase64(anyString())).thenReturn("enc");
        when(repository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        CardService.UploadResult res = service.uploadFromTxt(file);
        // unique numbers detected should be 3: 4111..., 5555..., 6011...
        assertEquals(3, res.totalFound());
        // inserted should be 2 because one already exists
        assertEquals(2, res.inserted());

        // verify encryption called for the two inserted normalized numbers
        verify(cryptoService, times(2)).encryptToBase64(anyString());
        verify(repository, times(2)).save(any(Card.class));
    }
}
