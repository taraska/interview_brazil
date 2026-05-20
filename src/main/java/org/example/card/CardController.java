package org.example.card;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/cards")
@Tag(name = "Cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    public record CardRequest(@NotBlank String number) {}

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Insert a single card number")
    public ResponseEntity<?> create(@Valid @RequestBody CardRequest req) {
        UUID id = cardService.upsertCard(req.number());
        return ResponseEntity.ok(Map.of("id", id));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a TXT file to insert many cards")
    public ResponseEntity<?> upload(@RequestPart("file") MultipartFile file) throws IOException {
        CardService.UploadResult result = cardService.uploadFromTxt(file);
        return ResponseEntity.ok(Map.of("total_found", result.totalFound(), "inserted", result.inserted()));
    }

    @GetMapping("/exists")
    @Operation(summary = "Check if a card exists and get its id if present")
    public ResponseEntity<?> exists(@RequestParam("number") String number) {
        Optional<UUID> id = cardService.findByNumber(number);
        return ResponseEntity.ok(Map.of(
                "exists", id.isPresent(),
                // Map.of disallows null values; tests expect empty for missing id
                "id", id.map(UUID::toString).orElse("")
        ));
    }
}
