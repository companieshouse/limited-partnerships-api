package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Service;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import uk.gov.companieshouse.GenerateEtagUtil;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.api.model.validationstatus.ValidationStatusError;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ResourceNotFoundException;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dao.PersonWithSignificantControlDao;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.PersonWithSignificantControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.PersonWithSignificantControlValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.TransactionService;
import uk.gov.companieshouse.limitedpartnershipsapi.utils.ApiLogger;
import uk.gov.companieshouse.limitedpartnershipsapi.utils.NationalityUtils;

import java.util.Collections;
import java.util.List;

import static java.util.Objects.requireNonNullElse;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.LINK_SELF;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.MetaDataUtils.copyMetaDataForPatch;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.MetaDataUtils.setAuditDetailsForPatch;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.TransactionalRollback.Operation.DELETION;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.TransactionalRollback.Operation.INSERTION;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.TransactionalRollback.executeWithTransactionalRollback;

@Service
public class PersonWithSignificantControlService {

    private final PersonWithSignificantControlRepository repository;
    private final PersonWithSignificantControlMapper mapper;
    private final TransactionService transactionService;
    private final PersonWithSignificantControlValidator personWithSignificantControlValidator;
    private final PersonWithSignificantControlValidationStatus personWithSignificantControlValidationStatus;

    public PersonWithSignificantControlService(PersonWithSignificantControlRepository repository,
                                               PersonWithSignificantControlMapper mapper,
                                               TransactionService transactionService,
                                               PersonWithSignificantControlValidator personWithSignificantControlValidator,
                                               PersonWithSignificantControlValidationStatus personWithSignificantControlValidationStatus
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.transactionService = transactionService;
        this.personWithSignificantControlValidator = personWithSignificantControlValidator;
        this.personWithSignificantControlValidationStatus = personWithSignificantControlValidationStatus;
    }

    public PersonWithSignificantControlDto getPersonWithSignificantControl(Transaction transaction, String personWithSignificantControlId) throws ResourceNotFoundException {

        var personWithSignificantControlDao = repository.findById(personWithSignificantControlId).orElseThrow(() -> new ResourceNotFoundException(String.format("Person with significant control resource with id %s not found", personWithSignificantControlId)));

        String kind = requireNonNullElse(personWithSignificantControlDao.getData().getKind(), FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL);

        checkPersonWithSignificantControlIsLinkedToTransaction(transaction, personWithSignificantControlId, kind);

        return mapper.daoToDto(personWithSignificantControlDao);
    }

    public List<PersonWithSignificantControlDto> getPersonWithSignificantControlList(Transaction transaction) throws ServiceException {
        List<PersonWithSignificantControlDto> personWithSignificantControlDtos = repository.findAllByTransactionIdOrderByUpdatedAtDesc(transaction.getId()).stream()
                .map(mapper::daoToDto)
                .toList();

        for (PersonWithSignificantControlDto personWithSignificantControlDto : personWithSignificantControlDtos) {
            boolean isCompleted = personWithSignificantControlValidationStatus.validate(personWithSignificantControlDto).isEmpty();
            personWithSignificantControlDto.getData().setCompleted(isCompleted);
        }

        return personWithSignificantControlDtos;
    }

    public List<PersonWithSignificantControlDataDto> getPersonWithSignificantControlDataList(Transaction transaction) {
        return repository.findAllByTransactionIdOrderByUpdatedAtDesc(transaction.getId()).stream()
                .map(mapper::daoToDto)
                .map(PersonWithSignificantControlDto::getData)
                .toList();
    }

    public String createPersonWithSignificantControl(PersonWithSignificantControlCreateContext context) throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        Transaction transaction = context.transaction();
        PersonWithSignificantControlDto personWithSignificantControlDto = context.personWithSignificantControlDto();
        String requestId = context.requestId();
        String userId = context.userId();

        validateHasPersonWithSignificantControlIsNotFalse(personWithSignificantControlDto, context.partnershipDto());

        var validator = personWithSignificantControlValidator.getValidatorByType(personWithSignificantControlDto.getData().getType());
        validator.validatePartial(personWithSignificantControlDto);

        handleLegalEntityRegistrationLocationOptionality(personWithSignificantControlDto.getData());

        PersonWithSignificantControlDao dao = mapper.dtoToDao(personWithSignificantControlDto);
        PersonWithSignificantControlDao insertedResource = insertDaoWithMetadata(requestId, transaction, userId, dao);
        String resourceUri = linkAndSaveDao(transaction, insertedResource.getId(), dao);

        String kind = requireNonNullElse(insertedResource.getData().getKind(), FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL);

        executeWithTransactionalRollback(
            requestId,
            insertedResource.getId(),
            () -> transactionService.updateTransactionWithLinksForResource(requestId, transaction, resourceUri, kind),
            INSERTION,
            () -> repository.deleteById(insertedResource.getId())
        );

        return insertedResource.getId();
    }

    public void updatePersonWithSignificantControl(Transaction transaction, String personWithSignificantControlId, PersonWithSignificantControlDataDto personWithSignificantControlChangesDataDto, String requestId, String userId) throws ServiceException, MethodArgumentNotValidException, NoSuchMethodException {
        var daoBeforePatch = repository.findById(personWithSignificantControlId).orElseThrow(() -> new ResourceNotFoundException(String.format("Person with significant control with id %s not found", personWithSignificantControlId)));
        String kind = requireNonNullElse(daoBeforePatch.getData().getKind(), FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL);
        checkPersonWithSignificantControlIsLinkedToTransaction(transaction, personWithSignificantControlId, kind);

        var dto = mapper.daoToDto(daoBeforePatch);

        var validator = personWithSignificantControlValidator.getValidatorByType(dto.getData().getType());
        mapper.update(personWithSignificantControlChangesDataDto, dto.getData());

        validator.validatePartial(dto);

        handleLegalEntityRegistrationLocationOptionality(dto.getData());
        NationalityUtils.handleSecondNationalityOptionality(personWithSignificantControlChangesDataDto, dto.getData());
        handlePersonOptionalFields(personWithSignificantControlChangesDataDto, dto.getData());

        var daoAfterPatch = mapper.dtoToDao(dto);
        // Need to ensure we don't lose the meta-data already set on the Mongo document (but lost when DAO is mapped to a DTO)
        copyMetaDataForPatch(daoBeforePatch, daoAfterPatch);
        setAuditDetailsForPatch(daoAfterPatch, userId);
        ApiLogger.infoContext(requestId, String.format("Person with significant control updated with id: %s", personWithSignificantControlId));

        repository.save(daoAfterPatch);
    }

    private void handleLegalEntityRegistrationLocationOptionality(PersonWithSignificantControlDataDto existingDataDto) {
        if (!PersonWithSignificantControlType.RELEVANT_LEGAL_ENTITY.equals(existingDataDto.getType())) {
            return;
        }

        if (Boolean.FALSE.equals(existingDataDto.getEnteredOnRegister())) {
            existingDataDto.setLegalEntityRegistrationLocation(null);
            existingDataDto.setLegalEntityRegisterName(null);
            existingDataDto.setRegisteredCompanyNumber(null);
        }
    }

    private void handlePersonOptionalFields(PersonWithSignificantControlDataDto changesDto, PersonWithSignificantControlDataDto data) {
        if (changesDto.getForename() != null && changesDto.getSurname() != null) {
            if (changesDto.getMiddleNames() == null) {
                data.setMiddleNames(null);
            }
            if (changesDto.getTitle() == null) {
                data.setTitle(null);
            }
        }
    }


    public void deletePersonWithSignificantControl(Transaction transaction, String personWithSignificantControlId, String requestId) throws ServiceException {
        PersonWithSignificantControlDao personWithSignificantControlDao = repository.findById(personWithSignificantControlId)
                .orElseThrow(() -> new ResourceNotFoundException(String.format("Person with significant control with id %s not found", personWithSignificantControlId)));

        String kind = requireNonNullElse(personWithSignificantControlDao.getData().getKind(), FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL);

        checkPersonWithSignificantControlIsLinkedToTransaction(transaction, personWithSignificantControlId, kind);

        var personWithSignificantControlUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, transaction.getId(), personWithSignificantControlId);

        repository.deleteById(personWithSignificantControlDao.getId());

        executeWithTransactionalRollback(
            requestId,
            personWithSignificantControlId,
            () -> transactionService.deleteTransactionResource(transaction.getId(), personWithSignificantControlUri, requestId),
            DELETION,
            () -> repository.save(personWithSignificantControlDao)
        );

        ApiLogger.infoContext(requestId, String.format("Person with significant control deleted with id: %s", personWithSignificantControlId));
    }

    public boolean hasPersonsWithSignificantControl(Transaction transaction) {
        return repository.countByTransactionId(transaction.getId()) > 0;
    }

    public List<ValidationStatusError> validatePersonsWithSignificantControl(Transaction transaction, PartnershipDto partnershipDto) throws ServiceException {
        List<PersonWithSignificantControlDto> personsWithSignificantControl = repository.findAllByTransactionIdOrderByUpdatedAtDesc(
                transaction.getId()).stream().map(mapper::daoToDto).toList();

        return personWithSignificantControlValidationStatus.validate(personsWithSignificantControl, partnershipDto, transaction);
    }

    private void validateHasPersonWithSignificantControlIsNotFalse(PersonWithSignificantControlDto personWithSignificantControlDto, PartnershipDto partnershipDto) throws MethodArgumentNotValidException, NoSuchMethodException {
        if (Boolean.FALSE.equals(partnershipDto.getData().getHasPersonWithSignificantControl())) {
            var bindingResult = new BeanPropertyBindingResult(personWithSignificantControlDto, PersonWithSignificantControlDataDto.class.getName());
            bindingResult.addError(new FieldError(PersonWithSignificantControlDataDto.class.getName(), "data.hasPersonWithSignificantControl", PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR));
            throw new MethodArgumentNotValidException(new MethodParameter(PersonWithSignificantControlDataDto.class.getConstructor(), -1), bindingResult);
        }
    }

    private PersonWithSignificantControlDao insertDaoWithMetadata(
            String requestId, Transaction transaction, String userId, PersonWithSignificantControlDao dao) {
        if (dao.getData().getKind() == null) {
            dao.getData().setKind(FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL);
        }

        dao.getData().setEtag(GenerateEtagUtil.generateEtag());
        dao.setCreatedBy(userId);
        dao.setUpdatedBy(userId);
        dao.setTransactionId(transaction.getId());

        PersonWithSignificantControlDao insertedResource = repository.insert(dao);
        ApiLogger.infoContext(requestId, String.format("Person with significant control resource created with id: %s", insertedResource.getId()));
        return insertedResource;
    }

    private String linkAndSaveDao(Transaction transaction, String resourceId, PersonWithSignificantControlDao dao) {
        var resourceUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, transaction.getId(), resourceId);
        dao.setLinks(Collections.singletonMap(LINK_SELF, resourceUri));
        repository.save(dao);
        return resourceUri;
    }

    private void checkPersonWithSignificantControlIsLinkedToTransaction(Transaction transaction, String personWithSignificantControlId, String kind) throws ResourceNotFoundException {
        String transactionId = transaction.getId();
        var resourceUri = String.format(URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL, transactionId, personWithSignificantControlId);

        if (!transactionService.isTransactionLinkedToResource(transaction, resourceUri, kind)) {
            throw new ResourceNotFoundException(String.format(
                    "Transaction id: %s does not have a resource that matches person with significant control id: %s", transactionId, personWithSignificantControlId));
        }
    }
}
