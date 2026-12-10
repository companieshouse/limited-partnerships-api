package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.bind.MethodArgumentNotValidException;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.api.model.validationstatus.ValidationStatusError;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PartnershipBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PersonWithSignificantControlBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.TransactionBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.enums.PartnershipType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dao.NatureOfControlDao;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dao.PersonWithSignificantControlDao;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.NatureOfControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.PersonWithSignificantControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.FilingMode;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.TransactionService;

import java.util.List;

import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.HAS_PSC_FALSE_WITH_EXISTING_PSCS_ERROR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.INVALID_CHARACTERS_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL;

@ExtendWith(MockitoExtension.class)
@SpringBootTest
class PersonWithSignificantControlServiceValidateTest {

    private static final String PSC_ID = "psc123";
    private static final String TRANSACTION_ID = TransactionBuilder.TRANSACTION_ID;

    private final Transaction transaction = new TransactionBuilder().withKindAndUri(
            FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL,
            URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL,
            PSC_ID
    ).build();

    private final PartnershipDto partnershipDto = new PartnershipBuilder().buildDto();

    @Autowired
    private PersonWithSignificantControlService service;

    @MockitoBean
    private PersonWithSignificantControlRepository repository;

    @MockitoBean
    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transaction.setFilingMode(FilingMode.REGISTRATION.getDescription());
    }

    @Nested
    class RelevantLegalEntity {
        @Test
        void shouldReturnNoErrorsWhenPSCDataIsValid() throws ServiceException {
            // given
            PersonWithSignificantControlDao personWithSignificantControlDao =
                    new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
            personWithSignificantControlDao.setTransactionId(TRANSACTION_ID);

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(personWithSignificantControlDao));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results).isEmpty();
        }

        @Test
        void shouldReturnErrorIfPOANotSupplied() throws ServiceException {
            // given
            PersonWithSignificantControlDao personWithSignificantControlDao =
                    new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
            personWithSignificantControlDao.getData().setPrincipalOfficeAddress(null);

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(personWithSignificantControlDao));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Principal office address is required", "data.principalOfficeAddress", null, null));
        }

        @Test
        void shouldReturnErrorsIfMandatoryDataIsMissing() throws ServiceException {
            // given
            PersonWithSignificantControlDao personWithSignificantControlDao =
                    new PersonWithSignificantControlBuilder().withLegalEntityName(null).relevantLegalEntityDao();

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(personWithSignificantControlDao));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Name is required", "data.legalEntityName", null, null));
        }

        @Test
        void shouldReturnErrorsIfDataIsInvalid() throws ServiceException {
            // given
            PersonWithSignificantControlDao personWithSignificantControlDao =
                    new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
            personWithSignificantControlDao.getData().setLegalEntityName("§§§§§§§");

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(personWithSignificantControlDao));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Name " + INVALID_CHARACTERS_MESSAGE, "data.legalEntityName", null, null));
        }
    }

    @Nested
    class OtherRegistrablePerson {

        private PersonWithSignificantControlDao otherRegistrablePersonPersonWithSignificantControl;

        @BeforeEach
        void setUp() {
            otherRegistrablePersonPersonWithSignificantControl =
                    new PersonWithSignificantControlBuilder().otherRegistrablePersonDao();
        }

        @Test
        void shouldReturnNoErrorsWhenPSCDataIsValid() throws ServiceException {
            // given
            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(otherRegistrablePersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results).isEmpty();
        }

        @Test
        void shouldReturnErrorIfPOANotSupplied() throws ServiceException {
            // given
            otherRegistrablePersonPersonWithSignificantControl.getData().setPrincipalOfficeAddress(null);

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(otherRegistrablePersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);

            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Principal office address is required", "data.principalOfficeAddress", null, null));
        }

        @Test
        void shouldReturnErrorsIfDataIsInvalid() throws ServiceException {
            // given
            otherRegistrablePersonPersonWithSignificantControl.getData().setLegalEntityName("§§§§§§§");

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(otherRegistrablePersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Name " + INVALID_CHARACTERS_MESSAGE, "data.legalEntityName", null, null));
        }
    }

    @Nested
    class IndividualPerson {

        private PersonWithSignificantControlDao individualPersonPersonWithSignificantControl;

        @BeforeEach
        void setUp() {
            individualPersonPersonWithSignificantControl =
                    new PersonWithSignificantControlBuilder().individualPersonDao();
        }

        @Test
        void shouldReturnNoErrorsWhenPSCDataIsValid() throws ServiceException {
            // given
            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(individualPersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results).isEmpty();
        }

        @Test
        void shouldReturnErrorIfPOANotSupplied() throws ServiceException {
            // given
            individualPersonPersonWithSignificantControl.getData().setUsualResidentialAddress(null);

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(individualPersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);

            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Usual residential address is required", "data.usualResidentialAddress", null, null));
        }

        @Test
        void shouldReturnErrorIfServiceAddressNotSupplied() throws ServiceException {
            // given
            individualPersonPersonWithSignificantControl.getData().setServiceAddress(null);

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(individualPersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);

            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Service address is required", "data.serviceAddress", null, null));
        }

        @Test
        void shouldReturnErrorsIfDataIsInvalid() throws ServiceException {
            // given
            individualPersonPersonWithSignificantControl.getData().setForename("§§§§§§§");

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(individualPersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Forename " + INVALID_CHARACTERS_MESSAGE, "data.forename", null, null));
        }

        @Test
        void shouldReturnErrorsIfNocIsInvalid() throws ServiceException {
            // given
            NatureOfControlDao natureOfControlDao = new NatureOfControlDao();
            natureOfControlDao.setType(NatureOfControlType.INDIVIDUAL);

            natureOfControlDao.setShareOfAssets25To50(true);
            natureOfControlDao.setRightToAppointmentAndRemove(false);

            individualPersonPersonWithSignificantControl.getData().setNaturesOfControl(List.of(natureOfControlDao));

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(individualPersonPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results)
                .singleElement()
                .usingRecursiveComparison()
                .isEqualTo(new ValidationStatusError("Invalid nature of control combination", "data.natures_of_control", null, null));
        }
    }

    @Nested
    class ProtectedIndividualPerson {
        private PersonWithSignificantControlDao protectedIndividualPersonWithSignificantControl;

        @BeforeEach
        void setUp() {
            protectedIndividualPersonWithSignificantControl =
                new PersonWithSignificantControlBuilder().protectedIndividualPersonDao();
        }

        @Test
        void shouldReturnNoErrorsWhenPSCDataIsValid() throws ServiceException {
            // given
            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(protectedIndividualPersonWithSignificantControl));

            // when
            List<ValidationStatusError> results = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            // then
            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(results).isEmpty();
        }
    }

    @Nested
    class UnknownType {
        @Test
        void shouldReturnErrorOnPartialValidation() {
            var pscDto = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
            pscDto.getData().setType(PersonWithSignificantControlType.UNKNOWN);

            MethodArgumentNotValidException exception = assertThrows(MethodArgumentNotValidException.class, () -> service.createPersonWithSignificantControl(
                    transaction,
                    pscDto,
                    "2121232",
                    "24234234"
            ));

            assertThat(exception.getMessage()).contains("Invalid person with significant control type specified");
        }

        @Test
        void shouldReturnErrorOnFullValidation() throws ServiceException {
            PersonWithSignificantControlDao personWithSignificantControlDao =
                    new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
            personWithSignificantControlDao.getData().setType(PersonWithSignificantControlType.UNKNOWN);

            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of(personWithSignificantControlDao));

            List<ValidationStatusError> errors = service.validatePersonsWithSignificantControl(transaction, partnershipDto);

            verify(repository).findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID);
            assertThat(errors)
                    .singleElement()
                    .usingRecursiveComparison()
                    .isEqualTo(new ValidationStatusError("Invalid person with significant control type specified", "data.type", null, null));
        }
    }

    @Nested
    class HasPersonWithSignificantControlFalseButPscsExist {
        private static final ValidationStatusError EXPECTED_ERROR =
                new ValidationStatusError(HAS_PSC_FALSE_WITH_EXISTING_PSCS_ERROR, "data.hasPersonWithSignificantControl", null, null);

        private PartnershipDto partnership(PartnershipType type, Boolean hasPsc) {
            PartnershipDto dto = new PartnershipBuilder().withPartnershipType(type).buildDto();
            dto.getData().setHasPersonWithSignificantControl(hasPsc);
            return dto;
        }

        private void givenPscExists() {
            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID))
                    .thenReturn(List.of(new PersonWithSignificantControlBuilder().relevantLegalEntityDao()));
        }

        @ParameterizedTest
        @EnumSource(value = PartnershipType.class, names = {"SLP", "SPFLP"})
        void shouldReturnErrorWhenHasPscIsFalseAndPscsExist(PartnershipType type) throws ServiceException {
            givenPscExists();

            List<ValidationStatusError> errors = service.validatePersonsWithSignificantControl(transaction, partnership(type, false));

            assertThat(errors).singleElement().usingRecursiveComparison().isEqualTo(EXPECTED_ERROR);
        }

        @ParameterizedTest
        @EnumSource(value = PartnershipType.class, names = {"SLP", "SPFLP"})
        void shouldNotReturnErrorWhenHasPscIsFalseAndNoPscsExist(PartnershipType type) throws ServiceException {
            when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION_ID)).thenReturn(List.of());

            List<ValidationStatusError> errors = service.validatePersonsWithSignificantControl(transaction, partnership(type, false));

            assertThat(errors).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = PartnershipType.class, names = {"SLP", "SPFLP"})
        void shouldNotReturnErrorWhenHasPscIsTrueAndPscsExist(PartnershipType type) throws ServiceException {
            givenPscExists();

            List<ValidationStatusError> errors = service.validatePersonsWithSignificantControl(transaction, partnership(type, true));

            assertThat(errors).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = PartnershipType.class, names = {"LP", "PFLP"})
        void shouldNotReturnErrorForNonScottishTypes(PartnershipType type) throws ServiceException {
            givenPscExists();

            List<ValidationStatusError> errors = service.validatePersonsWithSignificantControl(transaction, partnership(type, false));

            assertThat(errors).isEmpty();
        }

        @Test
        void shouldNotReturnErrorWhenNotRegistration() throws ServiceException {
            transaction.setFilingMode(FilingMode.TRANSITION.getDescription());
            givenPscExists();

            List<ValidationStatusError> errors = service.validatePersonsWithSignificantControl(transaction, partnership(PartnershipType.SLP, false));

            assertThat(errors).isEmpty();
        }
    }

}
