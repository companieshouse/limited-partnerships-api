package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import uk.gov.companieshouse.api.model.validationstatus.ValidationStatusError;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.PersonWithSignificantControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.natureofcontrol.NatureOfControlValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.ValidationStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.MAX_AGE_YEARS;

@Component
public class IndividualPersonValidatorStrategy extends PersonWithSignificantControlValidatorStrategy {

    private final Validator validator;
    private final ValidationStatus validationStatus;

    @Autowired
    public IndividualPersonValidatorStrategy(Validator validator,
                                             ValidationStatus validationStatus,
                                             NatureOfControlValidator natureOfControlValidator) {
        super(natureOfControlValidator);
        this.validator = validator;
        this.validationStatus = validationStatus;
    }

    @Override
    public void validatePartial(PersonWithSignificantControlDto personWithSignificantControlDto) throws NoSuchMethodException, MethodArgumentNotValidException, ServiceException {
        BindingResult bindingResult = new BeanPropertyBindingResult(personWithSignificantControlDto, DATA_DTO_CLASS_NAME);

        performAnnotationValidation(personWithSignificantControlDto, validator, bindingResult);
        super.checkPersonWithSignificantControlTypeUnchanged(personWithSignificantControlDto.getData(), PersonWithSignificantControlType.INDIVIDUAL_PERSON, bindingResult);

        // null checks for mandatory fields
        var data = personWithSignificantControlDto.getData();
        if (data.getConsentChecked() == null || Boolean.FALSE.equals(data.getConsentChecked())) {
            addError("data.consentChecked", "Consent must be checked", bindingResult);
        }
        checkNotNullOrEmpty(data.getForename(), "data.forename", "Forename is required", bindingResult);
        checkNotNullOrEmpty(data.getSurname(), "data.surname", "Surname is required", bindingResult);
        if (data.getDateOfBirth() == null) {
            addError("data.dateOfBirth", "Date of birth is required", bindingResult);
        } else if (data.getDateOfBirth().isBefore(LocalDate.now().minusYears(MAX_AGE_YEARS))) {
                addError("data.dateOfBirth", "Date of birth is too far in the past", bindingResult);
        }
        checkNotNullOrEmpty(data.getNationality1(), "data.nationality1", "First nationality is required", bindingResult);

        if (data.getNationality1() != null && data.getNationality1().equals(data.getNationality2())) {
            addError("data.nationality2", "Second nationality must be different from the first", bindingResult);
        }

        super.validateNaturesOfControl(personWithSignificantControlDto, bindingResult);

        if (bindingResult.hasErrors()) {
            var methodParameter = new MethodParameter(PersonWithSignificantControlDataDto.class.getConstructor(), -1);
            throw new MethodArgumentNotValidException(methodParameter, bindingResult);
        }
    }

    @Override
    public List<ValidationStatusError> validateFull(PersonWithSignificantControlDto personWithSignificantControlDto) throws ServiceException {
        List<ValidationStatusError> errorsList = new ArrayList<>();
        getPartialValidationErrors(personWithSignificantControlDto, validationStatus, errorsList);

        var dataDto = personWithSignificantControlDto.getData();

        if (dataDto.getUsualResidentialAddress() == null) {
            errorsList.add(validationStatus.createValidationStatusError("Usual residential address is required", "data.usualResidentialAddress"));
        }

        if (dataDto.getServiceAddress() == null) {
            errorsList.add(validationStatus.createValidationStatusError("Service address is required", "data.serviceAddress"));
        }

        return errorsList;
    }
}
