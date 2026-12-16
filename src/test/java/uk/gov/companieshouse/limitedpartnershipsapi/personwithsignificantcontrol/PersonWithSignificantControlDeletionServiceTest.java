package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PersonWithSignificantControlBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.TransactionBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.PartnershipService;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonWithSignificantControlDeletionServiceTest {

    private static final String REQUEST_ID = "request123";
    private static final String PSC_ID = PersonWithSignificantControlBuilder.PERSON_WITH_SIGNIFICANT_CONTROL_ID;

    private final Transaction transaction = new TransactionBuilder().build();

    @InjectMocks
    private PersonWithSignificantControlDeletionService service;

    @Mock
    private PersonWithSignificantControlService personWithSignificantControlService;

    @Mock
    private PartnershipService partnershipService;

    @Test
    void shouldClearPartnershipFlagAfterDeletingLastPsc() throws ServiceException {
        when(personWithSignificantControlService.hasPersonsWithSignificantControl(transaction)).thenReturn(false);

        service.deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);

        var order = inOrder(personWithSignificantControlService, partnershipService);
        order.verify(personWithSignificantControlService).deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);
        order.verify(personWithSignificantControlService).hasPersonsWithSignificantControl(transaction);
        order.verify(partnershipService).clearHasPersonWithSignificantControl(transaction, REQUEST_ID);
        order.verifyNoMoreInteractions();
    }

    @Test
    void shouldNotClearPartnershipFlagWhenOtherPscsRemain() throws ServiceException {
        when(personWithSignificantControlService.hasPersonsWithSignificantControl(transaction)).thenReturn(true);

        service.deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);

        var order = inOrder(personWithSignificantControlService);
        order.verify(personWithSignificantControlService).deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);
        order.verify(personWithSignificantControlService).hasPersonsWithSignificantControl(transaction);
        verifyNoInteractions(partnershipService);
    }

    @Test
    void shouldNotCheckRemainingPscsOrClearFlagWhenDeletionFails() throws ServiceException {
        var exception = new ServiceException("PSC deletion failed");
        doThrow(exception).when(personWithSignificantControlService)
                .deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);

        assertSame(exception, assertThrows(ServiceException.class,
                () -> service.deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID)));

        var order = inOrder(personWithSignificantControlService);
        order.verify(personWithSignificantControlService).deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);
        verifyNoMoreInteractions(personWithSignificantControlService);
        verifyNoInteractions(partnershipService);
    }

    @Test
    void shouldPropagateCountFailureWithoutClearingFlag() {
        var exception = new DataAccessResourceFailureException("PSC count failed");
        when(personWithSignificantControlService.hasPersonsWithSignificantControl(transaction)).thenThrow(exception);

        assertSame(exception, assertThrows(DataAccessResourceFailureException.class,
                () -> service.deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID)));
        verifyNoInteractions(partnershipService);
    }

    @Test
    void shouldPropagateFailureToClearPartnershipFlag() throws ServiceException {
        when(personWithSignificantControlService.hasPersonsWithSignificantControl(transaction)).thenReturn(false);
        var exception = new ServiceException("Partnership update failed");
        doThrow(exception).when(partnershipService).clearHasPersonWithSignificantControl(transaction, REQUEST_ID);

        assertSame(exception, assertThrows(ServiceException.class,
                () -> service.deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID)));

        var order = inOrder(personWithSignificantControlService, partnershipService);
        order.verify(personWithSignificantControlService).deletePersonWithSignificantControl(transaction, PSC_ID, REQUEST_ID);
        order.verify(personWithSignificantControlService).hasPersonsWithSignificantControl(transaction);
        order.verify(partnershipService).clearHasPersonWithSignificantControl(transaction, REQUEST_ID);
        order.verifyNoMoreInteractions();
    }
}
