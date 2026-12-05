package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;

import java.util.List;
import org.junit.jupiter.api.Test;

public class NameTokenizerTest {

  private static List<String> stems(final String name) {
    return NameTokenizer.tokenize(name).tokens().stream().map(Token::stem).toList();
  }

  @Test
  public void acronymAndSpacedAndHyphenated() {
    assertThat(stems("URLId"), empty()); // "url" and "id" are too short
    assertThat(stems("Order Details"), contains("order", "detail"));
    assertThat(stems("kebab-name"), contains("kebab", "name"));
  }

  @Test
  public void blankNames() {
    final Tokenization tokenization = NameTokenizer.tokenize("  ");
    assertThat(tokenization.segmentCount(), is(0));
    assertThat(tokenization.tokens(), empty());
    assertThat(NameTokenizer.tokenize(null).segmentCount(), is(0));
  }

  @Test
  public void caseInsensitive() {
    assertThat(stems("ORDERS"), contains("order"));
    assertThat(stems("Orders"), contains("order"));
    assertThat(stems("orders"), contains("order"));
  }

  @Test
  public void combiningMarksStayInWord() {
    // "e" followed by a combining acute accent
    // The word keeps the combining mark, and the stem is normalized to the composed
    // form
    final Token token = NameTokenizer.tokenize("café_name").tokens().get(0);
    assertThat(token.word(), is("café"));
    assertThat(token.stem(), is("café"));
    assertThat(stems("café_name"), contains("café", "name"));
  }

  @Test
  public void digitsSeparateWords() {
    assertThat(stems("address1"), contains("address"));
    assertThat(stems("abcd1efgh"), contains("abcd", "efgh"));
    assertThat(stems("kna1"), empty());
  }

  @Test
  public void firstSegment() {
    final List<Token> tokens = NameTokenizer.tokenize("customer_order").tokens();
    assertThat(tokens.get(0).isFirstSegment(), is(true));
    assertThat(tokens.get(1).isFirstSegment(), is(false));
    // Digits split a word but not the segment
    final List<Token> glued = NameTokenizer.tokenize("abcd1efgh").tokens();
    assertThat(glued.get(0).isFirstSegment(), is(true));
    assertThat(glued.get(1).isFirstSegment(), is(true));
    // The short first segment is dropped, so no token is in the first segment
    assertThat(NameTokenizer.tokenize("no_cust").tokens().get(0).isFirstSegment(), is(false));
  }

  @Test
  public void fullWidthLatinSharesStemWithAscii() {
    // The first word is "order" written in full-width Latin letters (ｏｒｄｅｒ)
    final Token fullWidth =
        NameTokenizer.tokenize("\uff4f\uff52\uff44\uff45\uff52_detail").tokens().get(0);
    // The stem is normalized to plain ASCII, so it matches the ASCII spelling
    assertThat(fullWidth.stem(), is("order"));
    // The word keeps the full-width letters as they were written
    assertThat(fullWidth.word(), is("\uff4f\uff52\uff44\uff45\uff52"));
    assertThat(stems("order_id"), contains("order"));
  }

  @Test
  public void halfWidthKatakanaSharesStemWithFullWidth() {
    // The same katakana word, juchuu (order), in half-width (ｼﾞｭﾁｭｳ) and full-width
    // (ジュチュウ)
    // characters
    final String halfWidth = "\uff7c\uff9e\uff6d\uff81\uff6d\uff73_detail";
    final String fullWidth = "\u30b8\u30e5\u30c1\u30e5\u30a6_id";
    // Both spellings normalize to the same full-width stem
    assertThat(stems(halfWidth).get(0), is("\u30b8\u30e5\u30c1\u30e5\u30a6"));
    assertThat(stems(fullWidth), contains("\u30b8\u30e5\u30c1\u30e5\u30a6"));
  }

  @Test
  public void ideographicSpaceSeparatesSegments() {
    // "customer order" is two words separated by an ideographic space (U+3000), as
    // used in CJK text
    final Tokenization tokenization = NameTokenizer.tokenize("customer\u3000order");
    assertThat(tokenization.segmentCount(), is(2));
    assertThat(tokenization.tokens().size(), is(2));
  }

  @Test
  public void minimumLengthUsesNormalizedForm() {
    // Half-width katakana with separate voicing marks (ｶﾞｷﾞｸﾞ) is six code points
    // as written,
    // but only three after normalization, which is below the minimum length
    assertThat(stems("\uff76\uff9e\uff77\uff9e\uff78\uff9e_id"), empty());
    // The full-width spelling (ガギグ) is three code points, so it is dropped too
    assertThat(stems("\u30ac\u30ae\u30b0_id"), empty());
  }

  @Test
  public void polishNamesWithAsciiBoundaries() {
    assertThat(stems("numerTelefonu"), contains("numer", "telefonu"));
    assertThat(stems("numer_telefonu"), contains("numer", "telefonu"));
    assertThat(stems("przedszkole_id"), contains("przedszkole"));
  }

  @Test
  public void punctuationSeparatesWords() {
    assertThat(stems("ORDER#"), contains("order"));
    assertThat(stems("SYS$X"), empty());
    assertThat(stems("SYS_C0012345"), empty());
  }

  @Test
  public void segmentCount() {
    assertThat(NameTokenizer.tokenize("customer").segmentCount(), is(1));
    assertThat(NameTokenizer.tokenize("address1").segmentCount(), is(1));
    assertThat(NameTokenizer.tokenize("customer_id").segmentCount(), is(2));
    assertThat(NameTokenizer.tokenize("shippingAddressLine").segmentCount(), is(3));
  }

  @Test
  public void shortTokens() {
    assertThat(stems("cust_no"), contains("cust"));
  }

  @Test
  public void singularWordsEndingInS() {
    assertThat(stems("status"), contains("status"));
    assertThat(stems("address"), contains("address"));
  }

  @Test
  public void tokenSegments() {
    final List<Token> tokens = NameTokenizer.tokenize("customer_order").tokens();
    assertThat(tokens.get(0).segment(), is(0));
    assertThat(tokens.get(1).segment(), is(1));
    final List<Token> glued = NameTokenizer.tokenize("abcd1efgh").tokens();
    assertThat(glued.get(0).segment(), is(0));
    assertThat(glued.get(1).segment(), is(0));
    // The short first segment is dropped, so the first token comes from segment 1
    assertThat(NameTokenizer.tokenize("no_cust").tokens().get(0).segment(), is(1));
  }

  @Test
  public void underscoreAndCamelCase() {
    assertThat(stems("customer_order"), contains("customer", "order"));
    assertThat(stems("shippingAddressLine"), contains("shipping", "address", "line"));
  }

  @Test
  public void wordIsLowercaseAndStemIsSingular() {
    final List<Token> tokens = NameTokenizer.tokenize("ORDERS").tokens();
    assertThat(tokens.get(0).word(), is("orders"));
    assertThat(tokens.get(0).stem(), is("order"));
  }
}
