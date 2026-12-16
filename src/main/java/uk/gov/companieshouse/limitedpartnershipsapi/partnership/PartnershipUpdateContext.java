package uk.gov.companieshouse.limitedpartnershipsapi.partnership;

import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipPatchDto;

public record PartnershipUpdateContext(PartnershipDto partnershipDto,
                                       PartnershipPatchDto partnershipPatchDto,
                                       Transaction transaction) {
}
