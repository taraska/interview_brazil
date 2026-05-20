package org.example.card;

import org.example.crypto.CryptoService;
import org.example.util.HashUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CardService {

    // Match 13–19 digits that may be separated by single spaces or dashes.
    // Example matches: 4111111111111111, 5555 5555 5555 4444, 6011-0009-9013-9424
    private static final Pattern CARD_PATTERN = Pattern.compile("(?<!\\d)(?:\\d[\\s-]?){12,18}\\d(?!\\d)");

    private final CardRepository repository;
    private final CryptoService cryptoService;

    public CardService(CardRepository repository, CryptoService cryptoService) {
        this.repository = repository;
        this.cryptoService = cryptoService;
    }

    @Transactional
    public UUID upsertCard(String fullNumber) {
        String number = normalize(fullNumber);
        String hash = HashUtil.sha256Hex(number);
        return repository.findByNumberHash(hash)
                .map(Card::getId)
                .orElseGet(() -> {
                    String enc = cryptoService.encryptToBase64(number);
                    Card saved = repository.save(new Card(enc, hash));
                    return saved.getId();
                });
    }

    @Transactional(readOnly = true)
    public Optional<UUID> findByNumber(String fullNumber) {
        String number = normalize(fullNumber);
        String hash = HashUtil.sha256Hex(number);
        return repository.findByNumberHash(hash).map(Card::getId);
    }

    @Transactional
    public UploadResult uploadFromTxt(MultipartFile file) throws IOException {
        int total = 0;
        int inserted = 0;
        Set<String> uniqueNumbers = new LinkedHashSet<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Matcher m = CARD_PATTERN.matcher(line);
                while (m.find()) {
                    String candidate = m.group();
                    String number = normalize(candidate);
                    int len = number.length();
                    if (len >= 13 && len <= 19 && isLuhnValid(number)) {
                        uniqueNumbers.add(number);
                    }
                }
            }
        }
        total = uniqueNumbers.size();
        for (String number : uniqueNumbers) {
            String hash = HashUtil.sha256Hex(number);
            if (repository.findByNumberHash(hash).isEmpty()) {
                String enc = cryptoService.encryptToBase64(number);
                repository.save(new Card(enc, hash));
                inserted++;
            }
        }
        return new UploadResult(total, inserted);
    }

    public record UploadResult(int totalFound, int inserted) {}

    private String normalize(String s) {
        return s.replaceAll("\\D+", "");
    }

    // Standard Luhn checksum validation for card numbers
    private boolean isLuhnValid(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}
