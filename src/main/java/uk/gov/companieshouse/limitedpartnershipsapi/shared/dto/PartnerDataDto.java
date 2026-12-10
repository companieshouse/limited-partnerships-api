package uk.gov.companieshouse.limitedpartnershipsapi.shared.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.enums.PartnershipType;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Country;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.HasNationality;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Nationality;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.EnumValid;

import java.time.LocalDate;

import static uk.gov.companieshouse.limitedpartnershipsapi.generalpartner.dto.GeneralPartnerDataDto.SERVICE_ADDRESS_FIELD;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.INVALID_CHARACTERS_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.LONG_MAX_SIZE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.MAX_SIZE_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.MIN_SIZE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.MIN_SIZE_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.REG_EXP_FOR_ALLOWED_CHARACTERS;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.SHORT_MAX_SIZE;

public abstract class PartnerDataDto implements HasNationality {

    @JsonProperty("appointment_id")
    private String appointmentId;

    @JsonProperty("kind")
    private String kind;

    @JsonProperty("cease_date")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @PastOrPresent(message = "Cease date must not be in the future")
    private LocalDate ceaseDate;

    @JsonProperty("date_of_update")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @PastOrPresent(message = "Date of update must not be in the future")
    private LocalDate dateOfUpdate;

    @JsonProperty("remove_confirmation_checked")
    private boolean removeConfirmationChecked;

    @JsonProperty(SERVICE_ADDRESS_FIELD)
    @Valid
    private AddressDto serviceAddress;

    @JsonProperty("update_service_address_required")
    private Boolean updateServiceAddressRequired;

    @JsonProperty("appointment_previous_details")
    private AppointmentPreviousDetailsDto appointmentPreviousDetails;

    private PartnershipType partnershipType;

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public LocalDate getCeaseDate() {
        return ceaseDate;
    }

    public void setCeaseDate(LocalDate ceaseDate) {
        this.ceaseDate = ceaseDate;
    }

    public LocalDate getDateOfUpdate() {
        return dateOfUpdate;
    }

    public void setDateOfUpdate(LocalDate dateOfUpdate) {
        this.dateOfUpdate = dateOfUpdate;
    }

    public boolean getRemoveConfirmationChecked() {
        return removeConfirmationChecked;
    }

    public void setRemoveConfirmationChecked(boolean removeConfirmationChecked) {
        this.removeConfirmationChecked = removeConfirmationChecked;
    }

    public PartnershipType getPartnershipType() {
        return partnershipType;
    }

    public void setPartnershipType(PartnershipType partnershipType) {
        this.partnershipType = partnershipType;
    }

    public AddressDto getServiceAddress() {
        return serviceAddress;
    }

    public void setServiceAddress(AddressDto serviceAddress) {
        this.serviceAddress = serviceAddress;
    }

    public Boolean getUpdateServiceAddressRequired() {
        return updateServiceAddressRequired;
    }

    public void setUpdateServiceAddressRequired(Boolean updateServiceAddressRequired) {
        this.updateServiceAddressRequired = updateServiceAddressRequired;
    }

    public AppointmentPreviousDetailsDto getAppointmentPreviousDetails() {
        return appointmentPreviousDetails;
    }

    public void setAppointmentPreviousDetails(AppointmentPreviousDetailsDto appointmentPreviousDetails) {
        this.appointmentPreviousDetails = appointmentPreviousDetails;
    }

    // Person

    public static final String FORENAME_FIELD = "forename";
    public static final String SURNAME_FIELD = "surname";
    public static final String DATE_OF_BIRTH_FIELD = "date_of_birth";
    public static final String NATIONALITY1_FIELD = "nationality1";
    public static final String NATIONALITY2_FIELD = "nationality2";
    public static final String USUAL_RESIDENTIAL_ADDRESS_FIELD = "usual_residential_address";

    @JsonProperty(FORENAME_FIELD)
    @Size(min = MIN_SIZE, message = "Forename " + MIN_SIZE_MESSAGE)
    @Size(max = SHORT_MAX_SIZE, message = "Forename " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Forename " + INVALID_CHARACTERS_MESSAGE)
    private String forename;

    @JsonProperty("former_names")
    @Size(max = LONG_MAX_SIZE, message = "Former names " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Former names " + INVALID_CHARACTERS_MESSAGE)
    private String formerNames;

    @JsonProperty(SURNAME_FIELD)
    @Size(min = MIN_SIZE, message = "Last name " + MIN_SIZE_MESSAGE)
    @Size(max = LONG_MAX_SIZE, message = "Last name " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Last name " + INVALID_CHARACTERS_MESSAGE)
    private String surname;

    @JsonProperty(DATE_OF_BIRTH_FIELD)
    @Past(message = "Date of birth must be in the past")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;

    @JsonProperty(NATIONALITY1_FIELD)
    @EnumValid(message = "First nationality must be valid")
    private Nationality nationality1;

    @JsonProperty(NATIONALITY2_FIELD)
    @EnumValid(message = "Second nationality must be valid")
    private Nationality nationality2;

    @JsonProperty(USUAL_RESIDENTIAL_ADDRESS_FIELD)
    @Valid
    private AddressDto usualResidentialAddress;

    @JsonProperty("update_usual_residential_address_required")
    private Boolean updateUsualResidentialAddressRequired;

    public String getForename() {
        return forename;
    }

    public void setForename(String forename) {
        this.forename = forename;
    }

    public String getFormerNames() {
        return formerNames;
    }

    public void setFormerNames(String formerNames) {
        this.formerNames = formerNames;
    }

    public String getSurname() {
        return surname;
    }

    public void setSurname(String surname) {
        this.surname = surname;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getNationality1() {
        return nationality1 != null ? nationality1.getDescription() : null;
    }

    public void setNationality1(Nationality nationality1) {
        this.nationality1 = nationality1;
    }

    public String getNationality2() {
        return nationality2 != null ? nationality2.getDescription() : null;
    }

    public void setNationality2(Nationality nationality2) {
        this.nationality2 = nationality2;
    }

    public AddressDto getUsualResidentialAddress() {
        return usualResidentialAddress;
    }

    public void setUsualResidentialAddress(AddressDto usualResidentialAddress) {
        this.usualResidentialAddress = usualResidentialAddress;
    }

    public Boolean getUpdateUsualResidentialAddressRequired() {
        return updateUsualResidentialAddressRequired;
    }

    public void setUpdateUsualResidentialAddressRequired(Boolean updateUsualResidentialAddressRequired) {
        this.updateUsualResidentialAddressRequired = updateUsualResidentialAddressRequired;
    }

    // Legal Entity

    public static final String LEGAL_ENTITY_NAME_FIELD = "legal_entity_name";
    public static final String LEGAL_FORM_FIELD = "legal_form";
    public static final String GOVERNING_LAW_FIELD = "governing_law";
    public static final String LEGAL_ENTITY_REGISTRATION_LOCATION_FIELD = "legal_entity_registration_location";
    public static final String ENTERED_ON_REGISTER_FIELD = "entered_on_register";
    public static final String LEGAL_ENTITY_REGISTER_NAME_FIELD = "legal_entity_register_name";
    public static final String REGISTERED_COMPANY_NUMBER_FIELD = "registered_company_number";
    public static final String DATE_EFFECTIVE_FROM_FIELD = "date_effective_from";
    public static final String PRINCIPAL_OFFICE_ADDRESS_FIELD = "principal_office_address";

    @JsonProperty(LEGAL_ENTITY_NAME_FIELD)
    @Size(min = MIN_SIZE, message = "Legal entity name " + MIN_SIZE_MESSAGE)
    @Size(max = LONG_MAX_SIZE, message = "Legal entity name " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Legal entity name " + INVALID_CHARACTERS_MESSAGE)
    private String legalEntityName;

    @JsonProperty(LEGAL_FORM_FIELD)
    @Size(min = MIN_SIZE, message = "Legal form " + MIN_SIZE_MESSAGE)
    @Size(max = LONG_MAX_SIZE, message = "Legal form " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Legal form " + INVALID_CHARACTERS_MESSAGE)
    private String legalForm;

    @JsonProperty(GOVERNING_LAW_FIELD)
    @Size(min = MIN_SIZE, message = "Governing law " + MIN_SIZE_MESSAGE)
    @Size(max = LONG_MAX_SIZE, message = "Governing law " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Governing law " + INVALID_CHARACTERS_MESSAGE)
    private String governingLaw;

    @JsonProperty(LEGAL_ENTITY_REGISTRATION_LOCATION_FIELD)
    @EnumValid(message = "Legal entity registration location must be valid")
    private Country legalEntityRegistrationLocation;

    @JsonProperty(ENTERED_ON_REGISTER_FIELD)
    private Boolean enteredOnRegister;

    @JsonProperty(LEGAL_ENTITY_REGISTER_NAME_FIELD)
    @Size(min = MIN_SIZE, message = "Legal entity register name " + MIN_SIZE_MESSAGE)
    @Size(max = LONG_MAX_SIZE, message = "Legal entity register name " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Legal entity register name " + INVALID_CHARACTERS_MESSAGE)
    private String legalEntityRegisterName;

    @JsonProperty(REGISTERED_COMPANY_NUMBER_FIELD)
    @Size(min = MIN_SIZE, message = "Registered company number " + MIN_SIZE_MESSAGE)
    @Size(max = LONG_MAX_SIZE, message = "Registered company number " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Registered company number " + INVALID_CHARACTERS_MESSAGE)
    private String registeredCompanyNumber;

    @JsonProperty("resignation_date")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate resignationDate;

    @JsonProperty(DATE_EFFECTIVE_FROM_FIELD)
    @JsonFormat(pattern = "yyyy-MM-dd")
    @PastOrPresent(message = "Partner date effective from must not be in the future")
    private LocalDate dateEffectiveFrom;

    @JsonProperty(PRINCIPAL_OFFICE_ADDRESS_FIELD)
    @Valid
    private AddressDto principalOfficeAddress;

    @JsonProperty("update_principal_office_address_required")
    private Boolean updatePrincipalOfficeAddressRequired;

    private boolean completed;

    public String getLegalEntityName() {
        return legalEntityName;
    }

    public void setLegalEntityName(String legalEntityName) {
        this.legalEntityName = legalEntityName;
    }

    public String getLegalForm() {
        return legalForm;
    }

    public void setLegalForm(String legalForm) {
        this.legalForm = legalForm;
    }

    public String getGoverningLaw() {
        return governingLaw;
    }

    public void setGoverningLaw(String governingLaw) {
        this.governingLaw = governingLaw;
    }

    public String getLegalEntityRegistrationLocation() {
        return legalEntityRegistrationLocation != null ? legalEntityRegistrationLocation.getDescription() : null;
    }

    public void setLegalEntityRegistrationLocation(Country legalEntityRegistrationLocation) {
        this.legalEntityRegistrationLocation = legalEntityRegistrationLocation;
    }

    public Boolean getEnteredOnRegister() {
        return enteredOnRegister;
    }

    public void setEnteredOnRegister(Boolean enteredOnRegister) {
        this.enteredOnRegister = enteredOnRegister;
    }

    public String getLegalEntityRegisterName() {
        return legalEntityRegisterName;
    }

    public void setLegalEntityRegisterName(String legalEntityRegisterName) {
        this.legalEntityRegisterName = legalEntityRegisterName;
    }

    public String getRegisteredCompanyNumber() {
        return registeredCompanyNumber;
    }

    public void setRegisteredCompanyNumber(String registeredCompanyNumber) {
        this.registeredCompanyNumber = registeredCompanyNumber;
    }

    public LocalDate getResignationDate() {
        return resignationDate;
    }

    public void setResignationDate(LocalDate resignationDate) {
        this.resignationDate = resignationDate;
    }

    public LocalDate getDateEffectiveFrom() {
        return dateEffectiveFrom;
    }

    public void setDateEffectiveFrom(LocalDate dateEffectiveFrom) {
        this.dateEffectiveFrom = dateEffectiveFrom;
    }

    public AddressDto getPrincipalOfficeAddress() {
        return principalOfficeAddress;
    }

    public void setPrincipalOfficeAddress(AddressDto principalOfficeAddress) {
        this.principalOfficeAddress = principalOfficeAddress;
    }

    public Boolean getUpdatePrincipalOfficeAddressRequired() {
        return updatePrincipalOfficeAddressRequired;
    }

    public void setUpdatePrincipalOfficeAddressRequired(Boolean updatePrincipalOfficeAddressRequired) {
        this.updatePrincipalOfficeAddressRequired = updatePrincipalOfficeAddressRequired;
    }

    public boolean getCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public boolean isLegalEntity() {
        return getLegalEntityName() != null
                || getLegalEntityRegistrationLocation() != null
                || getLegalEntityRegisterName() != null
                || getLegalForm() != null
                || getGoverningLaw() != null
                || getRegisteredCompanyNumber() != null;
    }
}
