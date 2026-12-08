package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.springframework.stereotype.Service;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.PartnershipService;

/**
 * Coordinates PSC deletion and partnership updates without coupling the PSC service to the partnership service.
 */
@Service
public class PersonWithSignificantControlDeletionService {

    private final PersonWithSignificantControlService personWithSignificantControlService;
    private final PartnershipService partnershipService;

    public PersonWithSignificantControlDeletionService(PersonWithSignificantControlService personWithSignificantControlService,
                                                       PartnershipService partnershipService) {
        this.personWithSignificantControlService = personWithSignificantControlService;
        this.partnershipService = partnershipService;
    }

    public void deletePersonWithSignificantControl(Transaction transaction, String personWithSignificantControlId, String requestId) throws ServiceException {
        personWithSignificantControlService.deletePersonWithSignificantControl(transaction, personWithSignificantControlId, requestId);

        // Deleting the last PSC resets the partnership's PSC declaration to unanswered (null), rather than false.
        if (!personWithSignificantControlService.hasPersonsWithSignificantControl(transaction)) {
            partnershipService.clearHasPersonWithSignificantControl(transaction, requestId);
        }
    }
}
