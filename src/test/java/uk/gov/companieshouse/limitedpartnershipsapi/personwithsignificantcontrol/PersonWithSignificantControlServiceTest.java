package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.MethodArgumentNotValidException;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PartnershipBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PersonWithSignificantControlBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.TransactionBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ResourceNotFoundException;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dao.PersonWithSignificantControlDao;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.NatureOfControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.PersonWithSignificantControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.PersonWithSignificantControlValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.PersonWithSignificantControlValidatorStrategy;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Nationality;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.TransactionService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.companieshouse.limitedpartnershipsapi.shared.Country.FRANCE;
import static uk.gov.companieshouse.limitedpartnershipsapi.shared.Nationality.SPANISH;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR;

@ExtendWith(MockitoExtension.class)
class PersonWithSignificantControlServiceTest {

    private static final String REQUEST_ID = "request123";
    private static final String USER_ID = "user123";
    private static final String PSC_ID = PersonWithSignificantControlBuilder.PERSON_WITH_SIGNIFICANT_CONTROL_ID;

    private final PartnershipDto partnershipDto = new PartnershipBuilder().buildDto();

    private static final Transaction TRANSACTION = new TransactionBuilder().withKindAndUri(
                    FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL,
                    URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL,
                    PSC_ID
            )
            .build();

    @InjectMocks
    private PersonWithSignificantControlService personWithSignificantControlService;

    @Mock
    private PersonWithSignificantControlRepository repository;

    @Mock
    private PersonWithSignificantControlMapper mapper;

    @Mock
    private TransactionService transactionService;

    @Mock
    private PersonWithSignificantControlValidator personWithSignificantControlValidator;

    @Mock
    private PersonWithSignificantControlValidatorStrategy personWithSignificantControlValidatorStrategy;

    @Mock
    private PersonWithSignificantControlValidationStatus personWithSignificantControlValidationStatus;

    @Captor
    private ArgumentCaptor<PersonWithSignificantControlDao> pscDaoArgumentCaptor;

    @Captor
    private ArgumentCaptor<PersonWithSignificantControlDto> pscDtoCaptor;

    @Test
    void testGetPersonWithSignificantControlSuccess() throws ServiceException {
        PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().individualPersonDao();

        when(repository.findById(PSC_ID))
                .thenReturn(Optional.of(dao));

        when(mapper.daoToDto(dao)).thenReturn(new PersonWithSignificantControlBuilder().individualPersonDto());
        when(transactionService.isTransactionLinkedToResource(any(), anyString(), anyString()))
                .thenReturn(true);

        var dto = personWithSignificantControlService.getPersonWithSignificantControl(TRANSACTION, PSC_ID);
        assertEquals("John", dto.getData().getForename());
        assertEquals("Smith", dto.getData().getSurname());
    }

    @Test
    void testGetPersonWithSignificantControlNotFound() {
        when(repository.findById(PSC_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException resourceNotFoundException = assertThrows(ResourceNotFoundException.class, () -> personWithSignificantControlService.getPersonWithSignificantControl(TRANSACTION, PSC_ID));
        assertEquals("Person with significant control resource with id " + PSC_ID + " not found", resourceNotFoundException.getMessage());
    }

    @Test
    void testGetPscTransactionLinkedToPersonWithSignificantControlFails() {
        PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().individualPersonDao();

        when(repository.findById(PSC_ID))
                .thenReturn(Optional.of(dao));

        when(transactionService.isTransactionLinkedToResource(eq(TRANSACTION), any(String.class), any(String.class)))
                .thenReturn(false);
        ResourceNotFoundException resourceNotFoundException = assertThrows(ResourceNotFoundException.class, () -> personWithSignificantControlService.getPersonWithSignificantControl(TRANSACTION, PSC_ID));
        assertEquals(String.format("Transaction id: %s does not have a resource that matches person with significant control id: %s", TRANSACTION.getId(), PSC_ID), resourceNotFoundException.getMessage());
    }

    @Test
    void testCreatePersonWithSignificantControlThrowsWhenHasPersonWithSignificantControlIsFalse() {
        PersonWithSignificantControlDto dto = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
        partnershipDto.getData().setHasPersonWithSignificantControl(false);

        MethodArgumentNotValidException exception = assertThrows(MethodArgumentNotValidException.class,
                () -> personWithSignificantControlService.createPersonWithSignificantControl(
                new PersonWithSignificantControlCreateContext(TRANSACTION, dto, partnershipDto, REQUEST_ID, USER_ID)));

        assertEquals(PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR,
                exception.getBindingResult().getFieldError("data.hasPersonWithSignificantControl").getDefaultMessage());
        verifyNoInteractions(repository, transactionService, personWithSignificantControlValidator);
    }

    @Test
    void testCreatePersonWithSignificantControlReturnsSuccess() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        var submissionUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);
        PersonWithSignificantControlDto dto =  new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
        PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

        when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
        when(mapper.dtoToDao(dto)).thenReturn(dao);
        when(repository.insert(dao)).thenReturn(dao);

        String submissionId = personWithSignificantControlService.createPersonWithSignificantControl(
                new PersonWithSignificantControlCreateContext(TRANSACTION, dto, partnershipDto, REQUEST_ID, USER_ID));

        verify(mapper, times(1)).dtoToDao(dto);
        verify(repository, times(1)).insert(dao);
        verify(repository, times(1)).save(pscDaoArgumentCaptor.capture());
        verify(transactionService, times(1)).updateTransactionWithLinksForResource(REQUEST_ID, TRANSACTION, submissionUri, dao.getData().getKind());

        PersonWithSignificantControlDao sentSubmission = pscDaoArgumentCaptor.getValue();
        assertEquals(USER_ID, sentSubmission.getCreatedBy());
        assertEquals(FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL, sentSubmission.getData().getKind());
        assertEquals(PSC_ID, submissionId);

        // Assert self link
        String expectedUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);
        assertEquals(expectedUri, sentSubmission.getLinks().get("self"));
    }

    @Test
    void testCreatePersonWithSignificantControlReturnsSuccessWhenEnteredOnRegisterFalseAndOptionalFieldsNull() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        var submissionUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);
        PersonWithSignificantControlDto dto = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
        PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

        dto.getData().setEnteredOnRegister(false);
        dao.getData().setEnteredOnRegister(false);

        when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
        when(mapper.dtoToDao(dto)).thenAnswer(invocation -> {
            var mappedDto = invocation.getArgument(0, PersonWithSignificantControlDto.class);
            dao.getData().setEnteredOnRegister(mappedDto.getData().getEnteredOnRegister());
            dao.getData().setLegalEntityRegistrationLocation(mappedDto.getData().getLegalEntityRegistrationLocation());
            dao.getData().setLegalEntityRegisterName(mappedDto.getData().getLegalEntityRegisterName());
            dao.getData().setRegisteredCompanyNumber(mappedDto.getData().getRegisteredCompanyNumber());
            return dao;
        });
        when(repository.insert(dao)).thenReturn(dao);

        String submissionId = personWithSignificantControlService.createPersonWithSignificantControl(
                new PersonWithSignificantControlCreateContext(TRANSACTION, dto, partnershipDto, REQUEST_ID, USER_ID));

        verify(mapper, times(1)).dtoToDao(dto);
        verify(repository, times(1)).insert(dao);
        verify(repository, times(1)).save(pscDaoArgumentCaptor.capture());
        verify(transactionService, times(1)).updateTransactionWithLinksForResource(REQUEST_ID, TRANSACTION, submissionUri, dao.getData().getKind());

        PersonWithSignificantControlDao sentSubmission = pscDaoArgumentCaptor.getValue();
        assertEquals(USER_ID, sentSubmission.getCreatedBy());
        assertEquals(FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL, sentSubmission.getData().getKind());
        assertEquals(PSC_ID, submissionId);

        assertFalse(sentSubmission.getData().getEnteredOnRegister());
        assertNull(sentSubmission.getData().getLegalEntityRegistrationLocation());
        assertNull(sentSubmission.getData().getLegalEntityRegisterName());
        assertNull(sentSubmission.getData().getRegisteredCompanyNumber());

        // Assert self link
        String expectedUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);
        assertEquals(expectedUri, sentSubmission.getLinks().get("self"));
    }

    @Test
    void testCreatePscWithNullKindDefaultsToPersonWithSignificantControl() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        PersonWithSignificantControlDto dto =  new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
        PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().withKind(null).relevantLegalEntityDao();


        when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
        when(mapper.dtoToDao(dto)).thenReturn(dao);
        when(repository.insert(dao)).thenReturn(dao);

        personWithSignificantControlService.createPersonWithSignificantControl(
                new PersonWithSignificantControlCreateContext(TRANSACTION, dto, partnershipDto, REQUEST_ID, USER_ID));

        verify(mapper, times(1)).dtoToDao(dto);
        verify(repository, times(1)).insert(dao);
        verify(repository, times(1)).save(pscDaoArgumentCaptor.capture());

        PersonWithSignificantControlDao sentSubmission = pscDaoArgumentCaptor.getValue();
        assertEquals(FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL, sentSubmission.getData().getKind());
    }

    @Test
    void testUpdatePersonWithSignificantControlPersistsUpdatedFieldsSuccessfully() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        var pscUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);

        PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().individualPersonDao();
        PersonWithSignificantControlDto existingDto = new PersonWithSignificantControlBuilder().individualPersonDto();
        PersonWithSignificantControlDataDto changesDataDto = new PersonWithSignificantControlBuilder()
                .withCountry(FRANCE)
                .withForename("Bob")
                .withFormerNames("Former")
                .withNationality1(SPANISH)
                .individualPersonDto().getData();

        PersonWithSignificantControlDao afterPatchDao = new PersonWithSignificantControlDao();

        when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
        when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
        when(transactionService.isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL)).thenReturn(true);
        when(mapper.daoToDto(existingDao)).thenReturn(existingDto);
        when(mapper.dtoToDao(existingDto)).thenReturn(afterPatchDao);

        assertNull(afterPatchDao.getId());
        assertNull(afterPatchDao.getCreatedAt());
        assertNull(afterPatchDao.getCreatedBy());
        assertNull(afterPatchDao.getLinks());
        assertNull(afterPatchDao.getTransactionId());

        personWithSignificantControlService.updatePersonWithSignificantControl(TRANSACTION, PSC_ID, changesDataDto, REQUEST_ID, USER_ID);

        verify(repository, times(1)).findById(PSC_ID);
        verify(mapper, times(1)).daoToDto(existingDao);
        verify(mapper, times(1)).update(changesDataDto, existingDto.getData());
        verify(repository, times(1)).save(pscDaoArgumentCaptor.capture());

        PersonWithSignificantControlDao savedDao = pscDaoArgumentCaptor.getValue();
        assertEquals(existingDao.getId(), savedDao.getId());
        assertEquals(existingDao.getCreatedAt(), savedDao.getCreatedAt());
        assertEquals(existingDao.getCreatedBy(), savedDao.getCreatedBy());
        assertEquals(existingDao.getLinks(), savedDao.getLinks());
        assertEquals(existingDao.getTransactionId(), savedDao.getTransactionId());
        assertEquals(USER_ID, savedDao.getUpdatedBy());
    }

    @Test
    void testUpdatePersonWithSignificantControlRemovesSecondNationalityWhenPatchedToNull() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        var pscUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);

        PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().individualPersonDao();
        PersonWithSignificantControlDto existingDto = new PersonWithSignificantControlBuilder().individualPersonDto();
        PersonWithSignificantControlDataDto changesDataDto = new PersonWithSignificantControlDataDto();
        changesDataDto.setNationality1(Nationality.FRENCH);
        changesDataDto.setNationality2(null);

        PersonWithSignificantControlDao afterPatchDao = new PersonWithSignificantControlDao();

        when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
        when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
        when(transactionService.isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL)).thenReturn(true);
        when(mapper.daoToDto(existingDao)).thenReturn(existingDto);
        when(mapper.dtoToDao(existingDto)).thenReturn(afterPatchDao);

        assertNotNull(existingDto.getData().getNationality2());

        personWithSignificantControlService.updatePersonWithSignificantControl(TRANSACTION, PSC_ID, changesDataDto, REQUEST_ID, USER_ID);

        verify(mapper, times(1)).update(changesDataDto, existingDto.getData());
        verify(mapper, times(1)).dtoToDao(pscDtoCaptor.capture());

        var capturedDto = pscDtoCaptor.getValue();
        assertNull(capturedDto.getData().getNationality2());
    }

    @Test
    void testUpdatePersonWithSignificantControlRemovesOptionalFieldsWhenPatchedToNull() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        var pscUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);

        PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().individualPersonDao();
        PersonWithSignificantControlDto existingDto = new PersonWithSignificantControlBuilder().individualPersonDto();
        PersonWithSignificantControlDataDto changesDataDto = new PersonWithSignificantControlDataDto();
        changesDataDto.setForename("Bob");
        changesDataDto.setSurname("Smith");
        changesDataDto.setTitle(null);
        changesDataDto.setMiddleNames(null);

        PersonWithSignificantControlDao afterPatchDao = new PersonWithSignificantControlDao();

        when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
        when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
        when(transactionService.isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL)).thenReturn(true);
        when(mapper.daoToDto(existingDao)).thenReturn(existingDto);
        when(mapper.dtoToDao(existingDto)).thenReturn(afterPatchDao);

        assertNotNull(existingDto.getData().getTitle());
        assertNotNull(existingDto.getData().getMiddleNames());

        personWithSignificantControlService.updatePersonWithSignificantControl(TRANSACTION, PSC_ID, changesDataDto, REQUEST_ID, USER_ID);

        verify(mapper, times(1)).update(changesDataDto, existingDto.getData());
        verify(mapper, times(1)).dtoToDao(pscDtoCaptor.capture());

        var capturedDto = pscDtoCaptor.getValue();
        assertNull(capturedDto.getData().getTitle());
        assertNull(capturedDto.getData().getMiddleNames());
    }

    @Test
    void testUpdatePersonWithSignificantControlNotFound() {
        when(repository.findById(PSC_ID)).thenReturn(Optional.empty());

        ResourceNotFoundException resourceNotFoundException = assertThrows(
                ResourceNotFoundException.class,
                () -> personWithSignificantControlService.updatePersonWithSignificantControl(TRANSACTION, PSC_ID, new PersonWithSignificantControlDataDto(), REQUEST_ID, USER_ID));
        assertEquals("Person with significant control with id " + PSC_ID + " not found", resourceNotFoundException.getMessage());
    }

    @Test
    void testUpdatePersonWithSignificantControlTransactionNotLinked() {
        PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
        var pscUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);

        when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
        when(transactionService.isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL)).thenReturn(false);

        ResourceNotFoundException resourceNotFoundException = assertThrows(
                ResourceNotFoundException.class,
                () -> personWithSignificantControlService.updatePersonWithSignificantControl(TRANSACTION, PSC_ID, new PersonWithSignificantControlDataDto(), REQUEST_ID, USER_ID));
        assertEquals(String.format("Transaction id: %s does not have a resource that matches person with significant control id: %s", TRANSACTION.getId(), PSC_ID), resourceNotFoundException.getMessage());
    }

    @Test
    void testDeletePersonWithSignificantControlSuccess() throws ServiceException {
        PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
        var pscUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);

        when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
        when(transactionService.isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL)).thenReturn(true);

        personWithSignificantControlService.deletePersonWithSignificantControl(TRANSACTION, PSC_ID, REQUEST_ID);

        verify(repository, times(1)).findById(PSC_ID);
        verify(transactionService, times(1)).isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL);
        verify(repository, times(1)).deleteById(PSC_ID);
        verify(transactionService, times(1)).deleteTransactionResource(TRANSACTION.getId(), pscUri, REQUEST_ID);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 2})
    void testHasPersonsWithSignificantControl(long count) {
        when(repository.countByTransactionId(TRANSACTION.getId())).thenReturn(count);

        assertEquals(count > 0, personWithSignificantControlService.hasPersonsWithSignificantControl(TRANSACTION));
        verify(repository).countByTransactionId(TRANSACTION.getId());
    }

    @Test
    void testDeletePersonWithSignificantControlNotFound() {
        when(repository.findById(PSC_ID)).thenReturn(Optional.empty());

        ResourceNotFoundException resourceNotFoundException = assertThrows(
                ResourceNotFoundException.class,
                () -> personWithSignificantControlService.deletePersonWithSignificantControl(TRANSACTION, PSC_ID, REQUEST_ID));
        assertEquals("Person with significant control with id " + PSC_ID + " not found", resourceNotFoundException.getMessage());
    }

    @Test
    void testDeletePersonWithSignificantControlTransactionNotLinked() {
        PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
        var pscUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, TRANSACTION.getId(), PSC_ID);

        when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
        when(transactionService.isTransactionLinkedToResource(TRANSACTION, pscUri, FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL)).thenReturn(false);

        ResourceNotFoundException resourceNotFoundException = assertThrows(
                ResourceNotFoundException.class,
                () -> personWithSignificantControlService.deletePersonWithSignificantControl(TRANSACTION, PSC_ID, REQUEST_ID));
        assertEquals(String.format("Transaction id: %s does not have a resource that matches person with significant control id: %s", TRANSACTION.getId(), PSC_ID), resourceNotFoundException.getMessage());
    }

    @Test
    void testGetPersonWithSignificantControlList() throws ServiceException{
        PersonWithSignificantControlDao personWithSignificantControlDao1 = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
        personWithSignificantControlDao1.setTransactionId(TRANSACTION.getId());
        PersonWithSignificantControlDao personWithSignificantControlDao2 = new PersonWithSignificantControlBuilder().otherRegistrablePersonDao();
        personWithSignificantControlDao2.setTransactionId(TRANSACTION.getId());
        List<PersonWithSignificantControlDao> personWithSignificantControlDaoList = List.of(personWithSignificantControlDao1, personWithSignificantControlDao2);

        when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION.getId())).thenReturn(personWithSignificantControlDaoList);

        PersonWithSignificantControlDto personWithSignificantControlDto1 = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
        PersonWithSignificantControlDto personWithSignificantControlDto2 = new PersonWithSignificantControlBuilder().otherRegistrablePersonDto();

        when(mapper.daoToDto(personWithSignificantControlDao1)).thenReturn(personWithSignificantControlDto1);
        when(mapper.daoToDto(personWithSignificantControlDao2)).thenReturn(personWithSignificantControlDto2);
        when(personWithSignificantControlValidationStatus.validate(any(PersonWithSignificantControlDto.class))).thenReturn(List.of());

        List<PersonWithSignificantControlDto> personWithSignificantControlDtoList = personWithSignificantControlService.getPersonWithSignificantControlList(TRANSACTION);

        assertThat(personWithSignificantControlDtoList)
                .containsExactly(personWithSignificantControlDto1, personWithSignificantControlDto2)
                .allMatch(dto -> dto.getData().isCompleted());
    }

    @Test
    void testGetPersonWithSignificantControlList_Empty() throws ServiceException{
        when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TRANSACTION.getId())).thenReturn(new ArrayList<>());

        List<PersonWithSignificantControlDto> personWithSignificantControlDtoList = personWithSignificantControlService.getPersonWithSignificantControlList(TRANSACTION);

        assertEquals(0, personWithSignificantControlDtoList.size());
    }

    @Test
    void testGetPersonWithSignificantControlDataList() {
        Transaction transaction = new TransactionBuilder().build();

        PersonWithSignificantControlDto personWithSignificantControlDto = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
        PersonWithSignificantControlDao personWithSignificantControlDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

        when(repository.findAllByTransactionIdOrderByUpdatedAtDesc(TransactionBuilder.TRANSACTION_ID)).thenReturn(List.of(personWithSignificantControlDao));
        when(mapper.daoToDto(any(PersonWithSignificantControlDao.class))).thenReturn(personWithSignificantControlDto);

        List<PersonWithSignificantControlDataDto> personWithSignificantControlDataList = personWithSignificantControlService.getPersonWithSignificantControlDataList(transaction);
        assertEquals(1, personWithSignificantControlDataList.size());
    }

    @Test
    void shouldRetrievePersonWithSignificantControlWithNatureOfControlTypes() throws ResourceNotFoundException {
        PersonWithSignificantControlDao personWithSignificantControlDao = new PersonWithSignificantControlBuilder().withNatureOfControlTypes(List.of(NatureOfControlType.INDIVIDUAL)).individualPersonDao();
        PersonWithSignificantControlDto personWithSignificantControlDto = new PersonWithSignificantControlBuilder().withNatureOfControlTypes(List.of(NatureOfControlType.fromString("INDIVIDUAL"))).individualPersonDto();

        when(repository.findById(PSC_ID)).thenReturn(Optional.of(personWithSignificantControlDao));
        when(transactionService.isTransactionLinkedToResource(any(), anyString(), anyString())).thenReturn(true);
        when(mapper.daoToDto(any(PersonWithSignificantControlDao.class))).thenReturn(personWithSignificantControlDto);

        var dto = personWithSignificantControlService.getPersonWithSignificantControl(TRANSACTION, PSC_ID);
        assertEquals(List.of(NatureOfControlType.INDIVIDUAL), dto.getData().getNatureOfControlTypes());
    }

    @Nested
    class Transactional {
        @Test
        void givenTransactionUpdateFails_whenCreatePsc_thenInsertedPscIsDeleted() throws ServiceException {
            PersonWithSignificantControlDto dto = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
            PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

            when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
            when(mapper.dtoToDao(dto)).thenReturn(dao);
            when(repository.insert(dao)).thenReturn(dao);
            doThrow(new ServiceException("Transaction update failed"))
                    .when(transactionService).updateTransactionWithLinksForResource(any(), any(), any(), any());

            assertThatThrownBy(() -> personWithSignificantControlService.createPersonWithSignificantControl(
                new PersonWithSignificantControlCreateContext(TRANSACTION, dto, partnershipDto, REQUEST_ID, USER_ID)))
                    .isInstanceOf(ServiceException.class)
                    .hasMessageContaining("Transaction update failed");

            verify(repository).deleteById(PSC_ID);
        }

        @Test
        void givenTransactionUpdateSucceeds_whenCreatePsc_thenInsertedPscIsNotDeleted() throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
            PersonWithSignificantControlDto dto = new PersonWithSignificantControlBuilder().relevantLegalEntityDto();
            PersonWithSignificantControlDao dao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

            when(personWithSignificantControlValidator.getValidatorByType(any(PersonWithSignificantControlType.class))).thenReturn(personWithSignificantControlValidatorStrategy);
            when(mapper.dtoToDao(dto)).thenReturn(dao);
            when(repository.insert(dao)).thenReturn(dao);

            personWithSignificantControlService.createPersonWithSignificantControl(
                new PersonWithSignificantControlCreateContext(TRANSACTION, dto, partnershipDto, REQUEST_ID, USER_ID));

            verify(repository, never()).deleteById(PSC_ID);
        }

        @Test
        void givenTransactionDeleteFails_whenDeletePsc_thenMongoDocumentIsRestored() throws ServiceException {
            PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

            when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
            when(transactionService.isTransactionLinkedToResource(any(), any(), any())).thenReturn(true);
            doThrow(new ServiceException("Transaction resource delete failed"))
                    .when(transactionService).deleteTransactionResource(any(), any(), any());

            assertThatThrownBy(() -> personWithSignificantControlService.deletePersonWithSignificantControl(TRANSACTION, PSC_ID, REQUEST_ID))
                    .isInstanceOf(ServiceException.class)
                    .hasMessageContaining("Transaction resource delete failed");

            // MongoDB was deleted first, then the transaction call failed — expect rollback save
            verify(repository).deleteById(PSC_ID);
            verify(repository).save(existingDao);
        }

        @Test
        void givenTransactionDeleteSucceeds_whenDeletePsc_thenMongoDocumentIsNotRestored() throws ServiceException {
            PersonWithSignificantControlDao existingDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();

            when(repository.findById(PSC_ID)).thenReturn(Optional.of(existingDao));
            when(transactionService.isTransactionLinkedToResource(any(), any(), any())).thenReturn(true);

            personWithSignificantControlService.deletePersonWithSignificantControl(TRANSACTION, PSC_ID, REQUEST_ID);

            // only deleteById — no rollback save
            verify(repository).deleteById(PSC_ID);
            verify(repository, never()).save(any());
        }
    }
}
