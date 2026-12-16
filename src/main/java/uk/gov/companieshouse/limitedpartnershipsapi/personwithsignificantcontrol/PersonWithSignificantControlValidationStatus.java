package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.api.model.validationstatus.ValidationStatusError;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.DataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.PersonWithSignificantControlValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.FilingMode;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.ValidationStatus;

import java.util.ArrayList;
import java.util.List;

import static uk.gov.companieshouse.limitedpartnershipsapi.shared.FilingMode.REGISTRATION;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.HAS_PSC_FALSE_WITH_EXISTING_PSCS_ERROR;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.SCOTTISH_PARTNERSHIP_TYPES;

@Component
public class PersonWithSignificantControlValidationStatus {
	private final PersonWithSignificantControlValidator personWithSignificantControlValidator;
	private final ValidationStatus validationStatus;

	@Autowired
	public PersonWithSignificantControlValidationStatus(PersonWithSignificantControlValidator personWithSignificantControlValidator,
														ValidationStatus validationStatus) {
		this.personWithSignificantControlValidator = personWithSignificantControlValidator;
		this.validationStatus = validationStatus;
	}

	public List<ValidationStatusError> validate(List<PersonWithSignificantControlDto> personsWithSignificantControl,
												PartnershipDto partnershipDto,
												Transaction transaction) throws ServiceException {
		List<ValidationStatusError> errorsList = new ArrayList<>();

		validateHasPersonWithSignificantControl(personsWithSignificantControl, partnershipDto, transaction, errorsList);

		for (PersonWithSignificantControlDto personWithSignificantControlDto : personsWithSignificantControl) {
			errorsList.addAll(validate(personWithSignificantControlDto));
		}

		return errorsList;
	}

	public List<ValidationStatusError> validate(PersonWithSignificantControlDto personWithSignificantControlDto) throws ServiceException {
		return personWithSignificantControlValidator
				.getValidatorByType(personWithSignificantControlDto.getData().getType())
				.validateFull(personWithSignificantControlDto);
	}

	private void validateHasPersonWithSignificantControl(List<PersonWithSignificantControlDto> personsWithSignificantControl,
														 PartnershipDto partnershipDto,
														 Transaction transaction,
														 List<ValidationStatusError> errorsList) {
		DataDto partnershipData = partnershipDto.getData();

		if (REGISTRATION.equals(FilingMode.fromDescription(transaction.getFilingMode()))
				&& SCOTTISH_PARTNERSHIP_TYPES.contains(partnershipData.getPartnershipType())
				&& Boolean.FALSE.equals(partnershipData.getHasPersonWithSignificantControl())
				&& !personsWithSignificantControl.isEmpty()) {
			errorsList.add(validationStatus.createValidationStatusError(
					HAS_PSC_FALSE_WITH_EXISTING_PSCS_ERROR,
					"data.hasPersonWithSignificantControl"));
		}
	}
}
