package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.NatureOfControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.PersonWithSignificantControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Country;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.HasNationality;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Nationality;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.dto.AddressDto;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.EnumValid;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.INVALID_CHARACTERS_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.LONG_MAX_SIZE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.MAX_SIZE_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.REG_EXP_FOR_ALLOWED_CHARACTERS;

public class PersonWithSignificantControlDataDto implements HasNationality {

    @JsonProperty("kind")
    private String kind;

    @JsonProperty("appointment_id")
    private String appointmentId;

    @JsonProperty("country")
    private Country country;

    @JsonProperty("date_effective_from")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateEffectiveFrom;

    @JsonProperty("resignation_date")
    private LocalDate resignationDate;

    @JsonProperty("natures_of_control")
    private List<NatureOfControlDto> naturesOfControl;

    @JsonProperty("service_address")
    @Valid
    private AddressDto serviceAddress;

    @JsonProperty("type")
    @EnumValid(message = "Type must be valid")
    private PersonWithSignificantControlType type;

    @JsonProperty("nature_of_control_types")
    @EnumValid(message = "Nature of control types must be valid")
    private List<NatureOfControlType> natureOfControlTypes;

    private boolean completed;

    public List<NatureOfControlType> getNatureOfControlTypes() {
        return natureOfControlTypes;
    }

    public void setNatureOfControlTypes(List<NatureOfControlType> natureOfControlTypes) {
        if (natureOfControlTypes != null) {
            this.natureOfControlTypes = natureOfControlTypes.stream().sorted().collect(Collectors.toCollection(ArrayList::new));
        }
    }

    // PERSON

    @JsonProperty("consent_checked")
    private Boolean consentChecked;

    @JsonProperty("title")
    @Size(max = 50, message = "Title " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Title " + INVALID_CHARACTERS_MESSAGE)
    private String title;

    @JsonProperty("forename")
    @Size(max = 50, message = "Forename " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Forename " + INVALID_CHARACTERS_MESSAGE)
    private String forename;

    @JsonProperty("middle_names")
    @Size(max = 50, message = "Middle names " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Middle names " + INVALID_CHARACTERS_MESSAGE)
    private String middleNames;

    @JsonProperty("former_names")
    @Size(max = LONG_MAX_SIZE, message = "Former names " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Former names " + INVALID_CHARACTERS_MESSAGE)
    private String formerNames;

    @JsonProperty("surname")
    @Size(max = LONG_MAX_SIZE, message = "Surname " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Surname " + INVALID_CHARACTERS_MESSAGE)
    private String surname;

    @JsonProperty("date_of_birth")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;

    @JsonProperty("nationality1")
    @EnumValid(message = "First nationality must be valid")
    private Nationality nationality1;

    @JsonProperty("nationality2")
    @EnumValid(message = "Second nationality must be valid")
    private Nationality nationality2;

    @JsonProperty("usual_residential_address")
    @Valid
    private AddressDto usualResidentialAddress;

    // RELEVANT LEGAL ENTITY (RLE) && OTHER REGISTRABLE PERSON (ORP)

    @JsonProperty("legal_entity_name")
    @Size(max = LONG_MAX_SIZE, message = "Name " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Name " + INVALID_CHARACTERS_MESSAGE)
    private String legalEntityName;

    @JsonProperty("legal_form")
    @Size(max = LONG_MAX_SIZE, message = "Legal form " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Legal form " + INVALID_CHARACTERS_MESSAGE)
    private String legalForm;

    @JsonProperty("governing_law")
    @Size(max = LONG_MAX_SIZE, message = "Governing law " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Governing law " + INVALID_CHARACTERS_MESSAGE)
    private String governingLaw;

    // RELEVANT LEGAL ENTITY (RLE) ONLY
    @JsonProperty("legal_entity_register_name")
    @Size(max = LONG_MAX_SIZE, message = "Legal entity register name " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Legal entity register name " + INVALID_CHARACTERS_MESSAGE)
    private String legalEntityRegisterName;

    @JsonProperty("entered_on_register")
    private Boolean enteredOnRegister;

    // RELEVANT LEGAL ENTITY (RLE) ONLY
    @JsonProperty("legal_entity_registration_location")
    @EnumValid(message = "Legal entity registration location must be valid")
    private Country legalEntityRegistrationLocation;

    // RELEVANT LEGAL ENTITY (RLE) ONLY
    @JsonProperty("registered_company_number")
    @Size(max = LONG_MAX_SIZE, message = "Registered company number " + MAX_SIZE_MESSAGE)
    @Pattern(regexp = REG_EXP_FOR_ALLOWED_CHARACTERS, message = "Registered company number " + INVALID_CHARACTERS_MESSAGE)
    private String registeredCompanyNumber;

    @JsonProperty("principal_office_address")
    @Valid
    private AddressDto principalOfficeAddress;

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Country getCountry() {
        return country;
    }

    public void setCountry(Country country) {
        this.country = country;
    }

    public LocalDate getDateEffectiveFrom() {
        return dateEffectiveFrom;
    }

    public void setDateEffectiveFrom(LocalDate dateEffectiveFrom) {
        this.dateEffectiveFrom = dateEffectiveFrom;
    }

    public LocalDate getResignationDate() {
        return resignationDate;
    }

    public void setResignationDate(LocalDate resignationDate) {
        this.resignationDate = resignationDate;
    }

    public List<NatureOfControlDto> getNaturesOfControl() {
        return naturesOfControl;
    }

    public void setNaturesOfControl(List<NatureOfControlDto> naturesOfControl) {
        if (naturesOfControl != null && natureOfControlTypes != null) {
            this.naturesOfControl = naturesOfControl.stream()
                    .filter(noc -> natureOfControlTypes.contains(noc.getType()))
                    .collect(Collectors.toCollection(ArrayList::new));
        } else {
            this.naturesOfControl = naturesOfControl;
        }
    }

    public AddressDto getServiceAddress() {
        return serviceAddress;
    }

    public void setServiceAddress(AddressDto serviceAddress) {
        this.serviceAddress = serviceAddress;
    }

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

    public String getLegalEntityRegisterName() {
        return legalEntityRegisterName;
    }

    public void setLegalEntityRegisterName(String legalEntityRegisterName) {
        this.legalEntityRegisterName = legalEntityRegisterName;
    }

    public Boolean getEnteredOnRegister() {
        return enteredOnRegister;
    }

    public void setEnteredOnRegister(Boolean enteredOnRegister) {
        this.enteredOnRegister = enteredOnRegister;
    }

    public String getLegalEntityRegistrationLocation() {
        return legalEntityRegistrationLocation != null ? legalEntityRegistrationLocation.getDescription() : null;
    }

    public void setLegalEntityRegistrationLocation(Country legalEntityRegistrationLocation) {
        this.legalEntityRegistrationLocation = legalEntityRegistrationLocation;
    }

    public String getRegisteredCompanyNumber() {
        return registeredCompanyNumber;
    }

    public void setRegisteredCompanyNumber(String registeredCompanyNumber) {
        this.registeredCompanyNumber = registeredCompanyNumber;
    }

    public AddressDto getPrincipalOfficeAddress() {
        return principalOfficeAddress;
    }

    public void setPrincipalOfficeAddress(AddressDto principalOfficeAddress) {
        this.principalOfficeAddress = principalOfficeAddress;
    }

    public PersonWithSignificantControlType getType() {
        return type;
    }

    public void setType(PersonWithSignificantControlType type) {
        this.type = type;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }



    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Boolean getConsentChecked() {
        return consentChecked;
    }

    public void setConsentChecked(Boolean consentChecked) {
        this.consentChecked = consentChecked;
    }

    public String getMiddleNames() {
        return middleNames;
    }

    public void setMiddleNames(String middleNames) {
        this.middleNames = middleNames;
    }
}

