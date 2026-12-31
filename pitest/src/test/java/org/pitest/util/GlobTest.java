package org.pitest.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.Test;

public class GlobTest {

  @Test
  public void shouldHandleEmptyStrings() {
    final Glob glob = new Glob("");
    assertThat(glob.matches("")).isTrue();
  }

  @Test
  public void shouldFindExactMatches() {
    final String value = "org.foo.foo";
    final Glob glob = new Glob(value);
    assertThat(glob.matches(value)).isTrue();
  }

  @Test
  public void shouldNotMatchNonMatchingStringWhenNoWildcardsPresent() {
    final String value = "org.foo.foo";
    final Glob glob = new Glob("org.foo");
    assertThat(glob.matches(value)).isFalse();
  }

  @Test
  public void shouldMatchEverythingAfterAStar() {
    final Glob glob = new Glob("org.foo.*");
    assertThat(glob.matches("org.foo.foo")).isTrue();
    assertThat(glob.matches("org.foo.")).isTrue();
    assertThat(glob.matches("org.foo.bar")).isTrue();
  }

  @Test
  public void shouldNotMatchIfContentDiffersBeforeAStar() {
    final Glob glob = new Glob("org.foo.*");
    assertThat(glob.matches("org.fo")).isFalse();
  }

  @Test
  public void shouldEscapeDotsInGeneratedRegex() {
    final Glob glob = new Glob("org.foo.bar");
    assertThat(glob.matches("orgafooabar")).isFalse();
  }

  @Test
  public void shouldSupportQuestionMarkWildCard() {
    final Glob glob = new Glob("org?foo?bar");
    assertThat(glob.matches("org.foo.bar")).isTrue();
    assertThat(glob.matches("orgafooabar")).isTrue();
  }

  @Test
  public void shouldEscapeEscapesInGeneratedRegex() {
    final Glob glob = new Glob("org.\\bar");
    assertThat(glob.matches("org.\\bar")).isTrue();
    assertThat(glob.matches("org.bar")).isFalse();
  }

  @Test
  public void shouldSupportMultipleWildcards() {
    final Glob glob = new Glob("foo*bar*car");
    assertThat(glob.matches("foo!!!bar!!!car")).isTrue();
    assertThat(glob.matches("foo!!!!!car")).isFalse();
  }

  @Test
  public void shouldBeCaseSensitive() {
    final Glob glob = new Glob("foo*bar*car");
    assertThat(glob.matches("foo!!!bar!!!car")).isTrue();
    assertThat(glob.matches("foo!!!Bar!!!car")).isFalse();
  }

  @Test
  public void matchesStringsWithPlusSign() {
    final Glob glob = new Glob("foo+bar+car");
    assertThat(glob.matches("foo+bar+car")).isTrue();
    assertThat(glob.matches("foo-Bar-car")).isFalse();
  }

  @Test
  public void shouldSupportDoubleStarPackageMatcher() {
    final Glob glob = new Glob("**.databinding.**.Foo");
    assertThat(glob.matches("databinding.Foo")).isTrue();
    assertThat(glob.matches("databinding.bar.Foo")).isTrue();
    assertThat(glob.matches("databinding.bar.car.Foo")).isTrue();
    assertThat(glob.matches("foo.databinding.Foo")).isTrue();
    assertThat(glob.matches("foo.car.databinding.bar.Foo")).isTrue();
    assertThat(glob.matches(".databinding.Foo")).isTrue();
    assertThat(glob.matches("databindingfoo.Foo")).isFalse();
    assertThat(glob.matches("foodatabinding.Foo")).isFalse();
    assertThat(glob.matches("databinding.fooFoo")).isFalse();
  }

  @Test
  public void escapesParentheses() {
    final Glob glob = new Glob("some () path");
    assertThat(glob.matches("some () path")).isTrue();
    assertThat(glob.matches("some path")).isFalse();
  }

  @Test
  public void escapesSquareBrackets() {
    final Glob glob = new Glob("some [] path");
    assertThat(glob.matches("some [] path")).isTrue();
    assertThat(glob.matches("some path")).isFalse();
  }

  @Test
  public void treatsPlusAsRegexQuantifierInTildeMode() {
    final Glob glob = new Glob("~a+b");
    assertThat(glob.matches("aaab")).isTrue();
    assertThat(glob.matches("a+b")).isFalse();
  }

  @Test
  public void treatsDigitClassAndPlusAsRegexInTildeMode() {
    final Glob glob = new Glob("~\\d+");
    assertThat(glob.matches("123")).isTrue();
    assertThat(glob.matches("12a")).isFalse();
    assertThat(glob.matches("\\d+")).isFalse();
  }

  @Test
  public void matchesClassNameWithRegexPlusInTildeMode() {
    final Glob glob = new Glob("~com\\.example\\.[A-Z][A-Za-z0-9_]+");
    assertThat(glob.matches("com.example.Foo")).isTrue();
    assertThat(glob.matches("com.example.Foo+")).isFalse();
  }

  @Test
  public void matchesNestedClassWithRegexDollarAndPlusInTildeMode() {
    final Glob glob = new Glob("~com\\.example\\.[A-Z][A-Za-z0-9_]*\\$[A-Za-z0-9_][A-Za-z0-9_]*");
    assertThat(glob.matches("com.example.Foo$Bar")).isTrue();
    assertThat(glob.matches("com.example.FooBar")).isFalse();

    final Glob withPlus = new Glob("~com\\.example\\.[A-Z][A-Za-z0-9_]*\\$[A-Za-z0-9_]+");
    assertThat(withPlus.matches("com.example.Foo$Bar")).isTrue();
    assertThat(withPlus.matches("com.example.Foo$")).isFalse();
  }

  @Test
  public void keepsPlusLiteralInGlobMode() {
    final Glob glob = new Glob("foo+bar");
    assertThat(glob.matches("foo+bar")).isTrue();
    assertThat(glob.matches("foooobar")).isFalse();
    assertThat(glob.matches("foobar")).isFalse();
  }

  @Test
  public void keepsRegexSpecialCharsInTildeMode() {
    final Glob glob = new Glob("~(a|b)+");
    assertThat(glob.matches("abab")).isTrue();
    assertThat(glob.matches("(a|b)+")).isFalse();

    final Glob brackets = new Glob("~[ab]+");
    assertThat(brackets.matches("aab")).isTrue();
    assertThat(brackets.matches("[ab]+")).isFalse();
  }

}
