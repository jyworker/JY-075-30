package com.emv.qrcode.decoder.mpm;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;

import com.emv.qrcode.core.exception.DuplicateTagException;
import com.emv.qrcode.core.exception.PresentedModeException;
import com.emv.qrcode.model.mpm.MerchantPresentedMode;
import com.emv.qrcode.model.mpm.Unreserved;
import com.emv.qrcode.model.mpm.UnreservedTemplate;

public class NestedTagTest {

  @Test
  public void testNestedSameTag_MPMlevel_UnreservedContext() throws PresentedModeException {
    final String encoded = "00020191320016A011223344998877910812345678";

    assertThatCode(() -> {
      final MerchantPresentedMode mpm = DecoderMpm.decode(encoded, MerchantPresentedMode.class);

      assertThat(mpm, not(nullValue()));
      assertThat(mpm.getPayloadFormatIndicator().getValue(), equalTo("01"));

      assertThat(mpm.getUnreserveds().size(), equalTo(1));
      final UnreservedTemplate unreservedTemplate = mpm.getUnreserveds().get("91");
      assertThat(unreservedTemplate.getTag(), equalTo("91"));

      final Unreserved unreserved = unreservedTemplate.getValue();
      assertThat(unreserved.getGloballyUniqueIdentifier().getValue(), equalTo("A011223344998877"));
      assertThat(unreserved.getContextSpecificData().size(), equalTo(1));
      assertThat(unreserved.getContextSpecificData().get("91").getValue(), equalTo("12345678"));
    }).doesNotThrowAnyException();
  }

  @Test
  public void testDirectDecodeNestedSameTag() throws PresentedModeException {
    final String unreservedTLV = "91320016A011223344998877910812345678";

    assertThatCode(() -> {
      final UnreservedTemplate unreservedTemplate = DecoderMpm.decode(unreservedTLV, UnreservedTemplate.class);

      assertThat(unreservedTemplate, not(nullValue()));
      assertThat(unreservedTemplate.getTag(), equalTo("91"));

      final Unreserved unreserved = unreservedTemplate.getValue();
      assertThat(unreserved.getGloballyUniqueIdentifier().getValue(), equalTo("A011223344998877"));
      assertThat(unreserved.getContextSpecificData().size(), equalTo(1));
      assertThat(unreserved.getContextSpecificData().get("91").getValue(), equalTo("12345678"));
    }).doesNotThrowAnyException();
  }

  @Test
  public void testMultipleUnreservedTemplates_OuterLevelDuplicateTag_ShouldThrow() throws PresentedModeException {
    final String encoded = "00020191100006ABCDEF91100006XYZ1236304ABCD";

    assertThatThrownBy(() -> {
      DecoderMpm.decode(encoded, MerchantPresentedMode.class);
    }).isInstanceOf(DuplicateTagException.class);
  }

  @Test
  public void testDirectDecodeUnreservedTemplate_DuplicateTagAtSameLevel_ShouldThrow() throws PresentedModeException {
    final String source = "91100006ABCDEF91100006XYZ123";

    assertThatThrownBy(() -> {
      DecoderMpm.decode(source, UnreservedTemplate.class);
    }).isInstanceOf(DuplicateTagException.class);
  }

  @Test
  public void testMultipleDifferentUnreservedTemplates_DifferentTags_ShouldSucceed() throws PresentedModeException {
    final String unreserved91 = "91100006ABCDEF";
    final String unreserved92 = "92100006XYZ123";
    final String encoded = "000201" + unreserved91 + unreserved92;

    assertThatCode(() -> {
      final MerchantPresentedMode mpm = DecoderMpm.decode(encoded, MerchantPresentedMode.class);

      assertThat(mpm.getUnreserveds().size(), equalTo(2));
      assertThat(mpm.getUnreserveds().get("91").getValue().getGloballyUniqueIdentifier().getValue(), equalTo("ABCDEF"));
      assertThat(mpm.getUnreserveds().get("92").getValue().getGloballyUniqueIdentifier().getValue(), equalTo("XYZ123"));
    }).doesNotThrowAnyException();
  }

  @Test
  public void testUnreservedDuplicateContextSpecificData_SameInnerLevelTag_ShouldThrow() throws PresentedModeException {
    final String innerUnreserved = "0004ABCD9104123491045678";
    final String unreservedTLV = "91" + String.format("%02d", innerUnreserved.length()) + innerUnreserved;

    assertThatThrownBy(() -> {
      DecoderMpm.decode(unreservedTLV, UnreservedTemplate.class);
    }).isInstanceOf(DuplicateTagException.class);
  }

  @Test
  public void testDirectDecodeUnreservedTemplate_DifferentTags_ShouldSucceed() throws PresentedModeException {
    final String tlv1 = "91100006ABCDEF";
    final String tlv2 = "92100006XYZ123";
    final String source = tlv1 + tlv2;

    assertThatCode(() -> {
      final UnreservedTemplate result = DecoderMpm.decode(source, UnreservedTemplate.class);
      assertThat(result, not(nullValue()));
    }).doesNotThrowAnyException();
  }

  @Test
  public void testDeeplyNestedCrossLevelSameTag_AdditionalDataField_ShouldNotThrow() throws PresentedModeException {
    final String paymentSystemSpecificInner = "0006GUID116204DATA";
    final String paymentSystemSpecificTemplate = "50" + String.format("%02d", paymentSystemSpecificInner.length()) + paymentSystemSpecificInner;
    final String additionalDataFieldTemplate = "62" + String.format("%02d", paymentSystemSpecificTemplate.length()) + paymentSystemSpecificTemplate;
    final String encoded = "000201" + additionalDataFieldTemplate + "63040000";

    assertThatCode(() -> {
      final MerchantPresentedMode mpm = DecoderMpm.decode(encoded, MerchantPresentedMode.class);
      assertThat(mpm, not(nullValue()));
      assertThat(mpm.getAdditionalDataField(), not(nullValue()));
    }).doesNotThrowAnyException();
  }

}
