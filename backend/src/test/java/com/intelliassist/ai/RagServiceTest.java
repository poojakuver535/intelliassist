package com.intelliassist.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.intelliassist.config.RagProperties;

/** Unit test of the RAG pipeline with a mocked Gemini client (no network). */
@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    @Mock
    private GeminiClient gemini;

    private InMemoryVectorStore store;
    private RagService ragService;

    @BeforeEach
    void setUp() {
        store = new InMemoryVectorStore();
        ragService = new RagService(gemini, store, new RagProperties(1000, 200, 2, 0.5, 6));
    }

    @Test
    void answer_retrievesRelevantChunks_putsThemInPrompt_andReturnsCitedSources() {
        store.addAll(List.of(
                new VectorEntry(1L, 7L, "Refund Policy", 3, "Refunds are accepted within 30 days.", new float[]{1f, 0f}),
                new VectorEntry(2L, 8L, "Shipping Guide", 1, "Orders ship in 2 days.", new float[]{0f, 1f})));
        when(gemini.embed("How long do I have to get a refund?", EmbeddingTaskType.RETRIEVAL_QUERY))
                .thenReturn(new float[]{0.95f, 0.05f});
        when(gemini.generate(anyString(), anyList())).thenReturn("You can get a refund within 30 days [1].");

        RagAnswer answer = ragService.answer("How long do I have to get a refund?", List.of());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GeminiMessage>> captor = ArgumentCaptor.forClass(List.class);
        verify(gemini).generate(eq(RagService.SYSTEM_INSTRUCTION), captor.capture());
        String prompt = captor.getValue().get(captor.getValue().size() - 1).text();

        assertThat(prompt).contains("Refunds are accepted within 30 days.")
                .contains("Refund Policy, page 3")
                .doesNotContain("Orders ship in 2 days."); // below min-score 0.5
        assertThat(answer.answer()).contains("30 days");
        assertThat(answer.sources()).hasSize(1);
        assertThat(answer.sources().get(0).documentTitle()).isEqualTo("Refund Policy");
        assertThat(answer.sources().get(0).pageNumber()).isEqualTo(3);
    }

    @Test
    void answer_withEmptyKnowledgeBase_skipsEmbedding_andTellsModelNothingWasFound() {
        when(gemini.generate(anyString(), anyList())).thenReturn("I could not find this in the knowledge base.");

        RagAnswer answer = ragService.answer("What is your phone number?", List.of());

        verify(gemini, never()).embed(anyString(), org.mockito.ArgumentMatchers.any());
        assertThat(answer.sources()).isEmpty();
    }

    @Test
    void buildUserPrompt_numbersPassages() {
        List<SearchResult> ctx = List.of(
                new SearchResult(new VectorEntry(1L, 1L, "Doc A", 1, "first", new float[]{1f}), 0.9),
                new SearchResult(new VectorEntry(2L, 1L, "Doc A", 2, "second", new float[]{1f}), 0.8));
        String prompt = ragService.buildUserPrompt("q?", ctx);
        assertThat(prompt).contains("[1] (Source: Doc A, page 1)").contains("[2] (Source: Doc A, page 2)")
                .endsWith("QUESTION:\nq?");
    }

    @Test
    void selectSources_returnsOnlyCitedPassages_andNoneWhenNothingCited() {
        List<SearchResult> ctx = List.of(
                new SearchResult(new VectorEntry(1L, 1L, "Doc A", 1, "first", new float[]{1f}), 0.9),
                new SearchResult(new VectorEntry(2L, 1L, "Doc A", 2, "second", new float[]{1f}), 0.8));
        assertThat(ragService.selectSources("I could not find this in the knowledge base.", ctx)).isEmpty();
        assertThat(ragService.selectSources("Only the second one [2] and a bogus [9].", ctx))
                .extracting(s -> s.pageNumber()).containsExactly(2);
    }

    @Test
    void renumberCitations_matchesSourceChipOrder_andDropsInvalidOnes() {
        assertThat(ragService.renumberCitations("Refunds take 30 days [2]. Shipping is free [4][2]. Bogus [9].", 4))
                .isEqualTo("Refunds take 30 days [1]. Shipping is free [2][1]. Bogus .");
        assertThat(ragService.renumberCitations("No citations.", 4)).isEqualTo("No citations.");
    }
}
