package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDto;

public record PersonWithSignificantControlCreateContext(Transaction transaction,
                                                        PersonWithSignificantControlDto personWithSignificantControlDto,
                                                        PartnershipDto partnershipDto,
                                                        String requestId,
                                                        String userId) {
}
