package org.example.card;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.security.JwtAuthFilter;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    JwtAuthFilter jwtAuthFilter; // satisfy SecurityConfig constructor

    @MockBean
    CardService cardService;

    @Test
    void create_returnsId() throws Exception {
        UUID id = UUID.randomUUID();
        when(cardService.upsertCard(anyString())).thenReturn(id);
        Map<String, String> body = Map.of("number", "4111 1111 1111 1111");

        mockMvc.perform(post("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void create_validationErrorOnBlankNumber() throws Exception {
        Map<String, String> body = Map.of("number", " ");
        mockMvc.perform(post("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void upload_returnsCounts() throws Exception {
        when(cardService.uploadFromTxt(any())).thenReturn(new CardService.UploadResult(5, 3));
        MockMultipartFile file = new MockMultipartFile("file", "cards.txt", "text/plain",
                "4111111111111111\n5555555555554444".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/cards/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_found").value(5))
                .andExpect(jsonPath("$.inserted").value(3));
    }

    @Test
    void exists_returnsExistsTrueWithId() throws Exception {
        UUID id = UUID.randomUUID();
        when(cardService.findByNumber(anyString())).thenReturn(Optional.of(id));

        mockMvc.perform(get("/cards/exists").param("number", "4111111111111111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(true))
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void exists_returnsExistsFalseWithNullId() throws Exception {
        when(cardService.findByNumber(anyString())).thenReturn(Optional.empty());

        mockMvc.perform(get("/cards/exists").param("number", "4111111111111111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(false))
                .andExpect(jsonPath("$.id").isEmpty());
    }
}
