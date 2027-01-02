package org.bibliotheca.books.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.bibliotheca.platform.rules.InvalidValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class BookDetailsTest {

  @ParameterizedTest
  @CsvSource({
    "9780140328721, 9780140328721",
    "978-0-14-032872-1, 9780140328721",
    "0140328726, 9780140328721",
    "0-8044-2957-X, 9780804429573",
    "080442957x, 9780804429573",
    "9791034304578, 9791034304578"
  })
  void oneSpellingForAnIsbn(String given, String digits) {
    assertThat(Isbn.of(given).digits()).isEqualTo(digits);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "9780140328722",
        "0140328727",
        "9770140328721",
        "978014032872",
        "abc",
        "٩٧٨٠١٤٠٣٢٨٧٢١"
      })
  void refusesWhatIsNoIsbn(String given) {
    assertThatThrownBy(() -> Isbn.of(given)).isInstanceOf(InvalidValue.class);
  }

  @ParameterizedTest
  @CsvSource({"eng, en", "fre, fr", "fra, fr", "ger, de", "yor, yo", "fil, fil"})
  void readsLanguagesFromRecords(String record, String code) {
    assertThat(Languages.fromRecord(record)).hasValue(code);
    assertThat(Languages.check(code)).isEqualTo(code);
  }

  @ParameterizedTest
  @ValueSource(strings = {"eng", "xx", "EN", "english", "e", ""})
  void oneCodeForALanguage(String code) {
    assertThatThrownBy(() -> Languages.check(code)).isInstanceOf(InvalidValue.class);
  }

  @Test
  void saysWhatReadersStillNeed() {
    BookDetails bare =
        new BookDetails("A title", null, null, null, null, null, null, null, null, null);
    assertThat(bare.missing()).containsExactly("language", "age_rating", "formats");
    BookDetails full =
        new BookDetails(
            "A title",
            null,
            "en",
            null,
            0,
            List.of("Fiction", "Fiction"),
            null,
            List.of(new BookFormat(null, FormatType.PRINT, null)),
            null,
            null);
    assertThat(full.missing()).isEmpty();
    assertThat(full.subjects()).containsExactly("Fiction");
  }
}
