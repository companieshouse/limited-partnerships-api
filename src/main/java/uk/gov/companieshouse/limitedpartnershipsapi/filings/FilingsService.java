package uk.gov.companieshouse.limitedpartnershipsapi.filings;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.handler.exception.URIValidationException;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.api.model.company.CompanyProfileApi;
import uk.gov.companieshouse.api.model.delta.officers.AppointmentFullRecordAPI;
import uk.gov.companieshouse.api.model.filinggenerator.FilingApi;
import uk.gov.companieshouse.api.model.payment.Cost;
import uk.gov.companieshouse.api.model.transaction.Resource;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.api.sdk.ApiClientService;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ResourceNotFoundException;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.generalpartner.GeneralPartnerService;
import uk.gov.companieshouse.limitedpartnershipsapi.generalpartner.dto.GeneralPartnerDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.generalpartner.dto.GeneralPartnerDto;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.LimitedPartnerService;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.dto.LimitedPartnerDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.dto.LimitedPartnerDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.PartnershipService;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.DataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.PersonWithSignificantControlService;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dto.PersonWithSignificantControlDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.FilingMode;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Nationality;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.PartnerKind;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.PartnershipKind;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.dto.AppointmentPreviousDetailsDto;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.dto.CompanyPreviousDetailsDto;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.dto.PartnerDataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.CompanyService;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.CostsService;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.PaymentService;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.TransactionService;
import uk.gov.companieshouse.limitedpartnershipsapi.utils.ApiLogger;
import uk.gov.companieshouse.limitedpartnershipsapi.utils.FilingKind;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_PAYMENT_METHOD;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_PAYMENT_REFERENCE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.GENERAL_PARTNER_FIELD;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.LIMITED_PARTNERSHIP_FIELD;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.LIMITED_PARTNER_FIELD;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.LINK_COSTS;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.PERSON_WITH_SIGNIFICANT_CONTROL_FIELD;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.SCOTTISH_PARTNERSHIP_TYPES;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.TRANSACTION_KEY;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_GENERAL_PARTNER;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_INCORPORATION;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_LIMITED_PARTNER;

@Service
public class FilingsService {

    public static final String LIMITED_PARTNERSHIP_REGISTRATION_FILING_DESCRIPTION = "Register a Limited Partnership";
    public static final String LIMITED_PARTNERSHIP_TRANSITION_FILING_DESCRIPTION = "Transition a Limited Partnership";
    public static final String LIMITED_PARTNERSHIP_POST_TRANSITION_FILING_DESCRIPTION = "Post Transition a Limited Partnership";

    private final PartnershipService partnershipService;
    private final GeneralPartnerService generalPartnerService;
    private final LimitedPartnerService limitedPartnerService;
    private final PersonWithSignificantControlService personWithSignificantControlService;
    private final TransactionService transactionService;
    private final PaymentService paymentService;
    private final ApiClientService apiClientService;
    private final CompanyService companyService;
    private final CostsService costsService;
    private final FilingKind filingKind;

    public FilingsService(PartnershipService partnershipService,
                          GeneralPartnerService generalPartnerService,
                          LimitedPartnerService limitedPartnerService,
                          PersonWithSignificantControlService personWithSignificantControlService,
                          TransactionService transactionService,
                          PaymentService paymentService,
                          FilingKind filingKind,
                          ApiClientService apiClientService,
                          CompanyService companyService,
                          CostsService costsService
    ) {

        this.partnershipService = partnershipService;
        this.generalPartnerService = generalPartnerService;
        this.limitedPartnerService = limitedPartnerService;
        this.personWithSignificantControlService = personWithSignificantControlService;
        this.transactionService = transactionService;
        this.paymentService = paymentService;
        this.filingKind = filingKind;
        this.apiClientService = apiClientService;
        this.companyService = companyService;
        this.costsService = costsService;
    }

    public FilingApi generateIncorporationFiling(Transaction transaction, String incorporationId) throws ServiceException {
        String submissionUri = String.format(URL_GET_INCORPORATION, transaction.getId(), incorporationId);
        if (!transactionService.isTransactionLinkedToLimitedPartnershipIncorporation(transaction, submissionUri)) {
            throw new ResourceNotFoundException(String.format(
                    "Transaction id: %s does not have a resource that matches incorporation id: %s", transaction.getId(), incorporationId));
        }

        var filing = new FilingApi();
        setFilingApiData(filing, transaction);

        Cost cost = costsService.getCost(incorporationId, "");
        addCostInFilingForRefundIfCostLinkExistsInResource(transaction, filing, cost);

        return filing;
    }

    private void setFilingApiData(FilingApi filing, Transaction transaction) throws ServiceException {
        var logMap = new HashMap<String, Object>();
        logMap.put(TRANSACTION_KEY, transaction.getId());

        Map<String, Object> data = new HashMap<>();

        var limitedPartnershipDto = partnershipService.getLimitedPartnership(transaction);
        List<GeneralPartnerDataDto> generalPartnerDataList = generalPartnerService.getGeneralPartnerDataList(transaction);
        List<LimitedPartnerDataDto> limitedPartnerDataList = limitedPartnerService.getLimitedPartnerDataList(transaction);
        List<PersonWithSignificantControlDataDto> personsWithSignificantControlDataList = personWithSignificantControlService.getPersonWithSignificantControlDataList(transaction);

        setSubmissionData(data, limitedPartnershipDto, generalPartnerDataList, limitedPartnerDataList, personsWithSignificantControlDataList, transaction, logMap);

        setPaymentData(data, transaction);
        filing.setData(data);
        filing.setKind(transaction.getFilingMode());
        setDescriptionFields(filing, transaction);
    }

    private void setSubmissionData(Map<String, Object> data,
                                   PartnershipDto partnershipDto,
                                   List<GeneralPartnerDataDto> generalPartnersDataList,
                                   List<LimitedPartnerDataDto> limitedPartnersDataList,
                                   List<PersonWithSignificantControlDataDto> personsWithSignificantControlDataList,
                                   Transaction transaction,
                                   Map<String, Object> logMap) {
        boolean isScottishPartnershipAndRegistrationFilingMode = SCOTTISH_PARTNERSHIP_TYPES.contains(partnershipDto.getData().getPartnershipType())
                && FilingMode.REGISTRATION.getDescription().equals(transaction.getFilingMode());

        data.put(LIMITED_PARTNERSHIP_FIELD, partnershipDto.getData());
        data.put(GENERAL_PARTNER_FIELD, generalPartnersDataList);
        data.put(LIMITED_PARTNER_FIELD, limitedPartnersDataList);
        if (isScottishPartnershipAndRegistrationFilingMode && !personsWithSignificantControlDataList.isEmpty()) {
            data.put(PERSON_WITH_SIGNIFICANT_CONTROL_FIELD, personsWithSignificantControlDataList);
        }

        ApiLogger.info("Submission data has been set on filing", logMap);
    }

    private void setDescriptionFields(FilingApi filing, Transaction transaction) {
        String transactionFilingMode = transaction.getFilingMode();
        if (transactionFilingMode.equals(FilingMode.REGISTRATION.getDescription())) {
            filing.setDescription(LIMITED_PARTNERSHIP_REGISTRATION_FILING_DESCRIPTION);
        } else if (transactionFilingMode.equals(FilingMode.TRANSITION.getDescription())) {
            filing.setDescription(LIMITED_PARTNERSHIP_TRANSITION_FILING_DESCRIPTION);
        } else {
            filing.setDescription(transaction.getDescription());
        }
        filing.setDescriptionValues(new HashMap<>());
    }

    public FilingApi generateGeneralPartnerFiling(Transaction transaction, String generalPartnerId) throws ResourceNotFoundException, ApiErrorResponseException, URIValidationException {
        GeneralPartnerDto generalPartnerDto = generalPartnerService.getGeneralPartner(transaction, generalPartnerId);
        GeneralPartnerDataDto generalPartnerDataDto = generalPartnerDto.getData();

        updatePartnerAddresses(generalPartnerDataDto);

        String partnerKind = generalPartnerDataDto.getKind();
        if (PartnerKind.isUpdatePartnerKind(partnerKind) || PartnerKind.isRemovePartnerKind(partnerKind)) {
            AppointmentFullRecordAPI appointmentFullRecordAPI = getAppointmentFullRecordAPI(generalPartnerDataDto, transaction);
            setExtraData(generalPartnerDataDto, appointmentFullRecordAPI);
            setFieldValuesForUpdatePartnerChanges(generalPartnerDataDto, appointmentFullRecordAPI);
        }

        String submissionUri = String.format(URL_GET_GENERAL_PARTNER, transaction.getId(), generalPartnerId);
        if (!transactionService.isTransactionLinkedToResource(transaction, submissionUri, generalPartnerDataDto.getKind())) {
            throw new ResourceNotFoundException(String.format(
                    "Transaction id: %s does not have a resource that matches General Partner id: %s", transaction.getId(), generalPartnerId));
        }

        var filing = new FilingApi();

        Map<String, Object> data = new HashMap<>();

        data.put(LIMITED_PARTNERSHIP_FIELD, buildLimitedPartnershipData(transaction, generalPartnerDataDto));
        data.put(GENERAL_PARTNER_FIELD, List.of(generalPartnerDataDto));

        String kind = filingKind.addSubKind(FilingMode.POST_TRANSITION.getDescription(), generalPartnerDataDto.getKind());
        filing.setKind(kind);
        setDescriptionFields(filing, transaction);
        filing.setData(data);

        return filing;
    }

    public FilingApi generateLimitedPartnerFiling(Transaction transaction, String limitedPartnerId) throws ResourceNotFoundException, ApiErrorResponseException, URIValidationException {
        LimitedPartnerDto limitedPartnerDto = limitedPartnerService.getLimitedPartner(transaction, limitedPartnerId);
        LimitedPartnerDataDto limitedPartnerDataDto = limitedPartnerDto.getData();

        updatePartnerAddresses(limitedPartnerDataDto);

        String partnerKind = limitedPartnerDataDto.getKind();
        if (PartnerKind.isUpdatePartnerKind(partnerKind) || PartnerKind.isRemovePartnerKind(partnerKind)) {
            AppointmentFullRecordAPI appointmentFullRecordAPI = getAppointmentFullRecordAPI(limitedPartnerDataDto, transaction);
            setExtraData(limitedPartnerDataDto, appointmentFullRecordAPI);
            setFieldValuesForUpdatePartnerChanges(limitedPartnerDataDto, appointmentFullRecordAPI);
        }

        String submissionUri = String.format(URL_GET_LIMITED_PARTNER, transaction.getId(), limitedPartnerId);
        if (!transactionService.isTransactionLinkedToResource(transaction, submissionUri, limitedPartnerDataDto.getKind())) {
            throw new ResourceNotFoundException(String.format(
                    "Transaction id: %s does not have a resource that matches Limited Partner id: %s", transaction.getId(), limitedPartnerId));
        }

        var filing = new FilingApi();

        Map<String, Object> data = new HashMap<>();

        data.put(LIMITED_PARTNERSHIP_FIELD, buildLimitedPartnershipData(transaction, limitedPartnerDataDto));
        data.put(LIMITED_PARTNER_FIELD, List.of(limitedPartnerDataDto));

        String kind = filingKind.addSubKind(FilingMode.POST_TRANSITION.getDescription(), limitedPartnerDataDto.getKind());
        filing.setKind(kind);
        setDescriptionFields(filing, transaction);
        filing.setData(data);

        return filing;
    }

    private void updatePartnerAddresses(PartnerDataDto partnerDataDto) {
        if (PartnerKind.isUpdatePartnerKind(partnerDataDto.getKind())) {
            if (partnerDataDto.getUpdateUsualResidentialAddressRequired() == Boolean.FALSE) {
                partnerDataDto.setUsualResidentialAddress(null);
            }

            if (partnerDataDto.getUpdatePrincipalOfficeAddressRequired() == Boolean.FALSE) {
                partnerDataDto.setPrincipalOfficeAddress(null);
            }

            if (partnerDataDto.getUpdateServiceAddressRequired() == Boolean.FALSE) {
                partnerDataDto.setServiceAddress(null);
            }
        }
    }

    private void setExtraData(PartnerDataDto partnerDataDto, AppointmentFullRecordAPI appointmentFullRecordAPI) {
        String partnerKind = partnerDataDto.getKind();

        if (!PartnerKind.isUpdatePartnerKind(partnerKind) &&
                !PartnerKind.isRemovePartnerKind(partnerKind)) {
            return;
        }

        setSensitiveData(partnerDataDto, appointmentFullRecordAPI);

        AppointmentPreviousDetailsDto appointmentPreviousDetails = new AppointmentPreviousDetailsDto();

        if (partnerKind.contains("person")) {
            appointmentPreviousDetails.setForename(appointmentFullRecordAPI.getForename());
            appointmentPreviousDetails.setSurname(appointmentFullRecordAPI.getSurname());
            appointmentPreviousDetails.setDateOfBirth(LocalDate.of(
                    appointmentFullRecordAPI.getDateOfBirth().getYear(),
                    appointmentFullRecordAPI.getDateOfBirth().getMonth(),
                    appointmentFullRecordAPI.getDateOfBirth().getDay()));
        } else {
            appointmentPreviousDetails.setLegalEntityName(appointmentFullRecordAPI.getName());

            // Allows the chips filing consumer to send empty values to CHIPS if the partner is no longer entered on a register
            var identification = appointmentFullRecordAPI.getIdentification();
            if (identification != null) {
                appointmentPreviousDetails.setLegalEntityRegisterName(identification.getPlaceRegistered());
                appointmentPreviousDetails.setRegisteredCompanyNumber(identification.getRegistrationNumber());
            }
        }

        partnerDataDto.setAppointmentPreviousDetails(appointmentPreviousDetails);
    }

    private AppointmentFullRecordAPI getAppointmentFullRecordAPI(PartnerDataDto partnerDataDto, Transaction transaction) throws URIValidationException, ApiErrorResponseException {
        String companyNumber = transaction.getCompanyNumber();
        String appointmentId = partnerDataDto.getAppointmentId();

        String uri = String.format("/company/%s/appointments/%s/full_record", companyNumber, appointmentId);
        ApiResponse<AppointmentFullRecordAPI> response = apiClientService.getInternalApiClient().privateDeltaResourceHandler().getAppointment(uri).execute();
        return response.getData();
    }

    private void setSensitiveData(PartnerDataDto partnerDataDto, AppointmentFullRecordAPI appointmentFullRecordAPI) {
        if (appointmentFullRecordAPI.getDateOfBirth() != null) {
            partnerDataDto.setDateOfBirth(LocalDate.of(
                    appointmentFullRecordAPI.getDateOfBirth().getYear(),
                    appointmentFullRecordAPI.getDateOfBirth().getMonth(),
                    appointmentFullRecordAPI.getDateOfBirth().getDay()));
        }
    }

    private void setFieldValuesForUpdatePartnerChanges(PartnerDataDto partnerDataDto, AppointmentFullRecordAPI appointmentFullRecordAPI) {
        if (PartnerKind.isUpdatePartnerPersonKind(partnerDataDto.getKind())) {
            setFieldValuesForUpdatePartnerPersonChanges(partnerDataDto, appointmentFullRecordAPI);
        } else if (PartnerKind.isUpdatePartnerLegalEntityKind(partnerDataDto.getKind())) {
            setFieldValuesForUpdatePartnerLegalEntityChanges(partnerDataDto, appointmentFullRecordAPI);
        }
    }

    private void setFieldValuesForUpdatePartnerPersonChanges(PartnerDataDto partnerDataDto, AppointmentFullRecordAPI appointmentFullRecordAPI) {
        var partnerForename = StringUtils.trim(partnerDataDto.getForename());
        var appointmentForename = StringUtils.trim(appointmentFullRecordAPI.getForename());
        if (partnerForename != null && partnerForename.equalsIgnoreCase(appointmentForename)) {
            partnerDataDto.setForename(null);
        }

        var partnerSurname = StringUtils.trim(partnerDataDto.getSurname());
        var appointmentSurname = StringUtils.trim(appointmentFullRecordAPI.getSurname());
        if (partnerSurname != null && partnerSurname.equalsIgnoreCase(appointmentSurname)) {
            partnerDataDto.setSurname(null);
        }

        setNationalitiesFields(partnerDataDto, appointmentFullRecordAPI);
    }

    private static void setNationalitiesFields(PartnerDataDto partnerDataDto, AppointmentFullRecordAPI appointmentFullRecordAPI) {
        String[] appointmentNationalities = appointmentFullRecordAPI.getNationality() != null
                ? appointmentFullRecordAPI.getNationality().split(",")
                : new String[0];
        String appointmentNationality1 = appointmentNationalities.length > 0 ? appointmentNationalities[0].trim() : null;
        String appointmentNationality2 = appointmentNationalities.length > 1 ? appointmentNationalities[1].trim() : null;

        var partnerNationality1 = StringUtils.trim(partnerDataDto.getNationality1());
        var partnerNationality2 = StringUtils.trim(partnerDataDto.getNationality2());

        boolean nationality1Changed = (partnerNationality1 == null)
                ? appointmentNationality1 != null
                : !partnerNationality1.equalsIgnoreCase(appointmentNationality1);
        boolean nationality2Changed = (partnerNationality2 == null)
                ? appointmentNationality2 != null
                : !partnerNationality2.equalsIgnoreCase(appointmentNationality2);

        if (nationality1Changed || nationality2Changed) {
            if (partnerNationality1 == null) {
                partnerDataDto.setNationality1(null);
                partnerDataDto.setNationality2(null);
                return;
            }

            partnerDataDto.setNationality1(Nationality.fromDescription(partnerNationality1));

            Nationality nationality2FromDescription = Nationality.fromDescription(partnerNationality2);
            Nationality nationality2 = nationality2FromDescription == Nationality.UNKNOWN ? null : nationality2FromDescription;
            partnerDataDto.setNationality2(nationality2);
        } else {
            partnerDataDto.setNationality1(null);
            partnerDataDto.setNationality2(null);
        }
    }

    private void setFieldValuesForUpdatePartnerLegalEntityChanges(PartnerDataDto partnerDataDto, AppointmentFullRecordAPI appointmentFullRecordAPI) {
        var partnerLegalEntityName = StringUtils.trim(partnerDataDto.getLegalEntityName());
        var appointmentLegalEntityName = StringUtils.trim(appointmentFullRecordAPI.getName());
        if (partnerLegalEntityName != null && partnerLegalEntityName.equalsIgnoreCase(appointmentLegalEntityName)) {
            partnerDataDto.setLegalEntityName(null);
        }

        var identification = appointmentFullRecordAPI.getIdentification();
        if (identification == null) {
            return;
        }

        var partnerLegalForm = StringUtils.trim(partnerDataDto.getLegalForm());
        var identificationLegalForm = StringUtils.trim(identification.getLegalForm());
        if (partnerLegalForm != null && partnerLegalForm.equalsIgnoreCase(identificationLegalForm)) {
            partnerDataDto.setLegalForm(null);
        }

        var partnerGoverningLaw = StringUtils.trim(partnerDataDto.getGoverningLaw());
        var identificationGoverningLaw = StringUtils.trim(identification.getLegalAuthority());
        if (partnerGoverningLaw != null && partnerGoverningLaw.equalsIgnoreCase(identificationGoverningLaw)) {
            partnerDataDto.setGoverningLaw(null);
        }

        var partnerLegalEntityRegisterName = StringUtils.trim(partnerDataDto.getLegalEntityRegisterName());
        var identificationPlaceRegistered = StringUtils.trim(identification.getPlaceRegistered());
        if (partnerLegalEntityRegisterName != null && partnerLegalEntityRegisterName.equalsIgnoreCase(identificationPlaceRegistered)) {
            partnerDataDto.setLegalEntityRegisterName(null);
        }

        var partnerLegalEntityRegistrationLocation = StringUtils.trim(partnerDataDto.getLegalEntityRegistrationLocation());
        var identificationRegisterLocation = StringUtils.trim(identification.getRegisterLocation());
        if (partnerLegalEntityRegistrationLocation != null && partnerLegalEntityRegistrationLocation.equalsIgnoreCase(identificationRegisterLocation)) {
            partnerDataDto.setLegalEntityRegistrationLocation(null);
        }

        var partnerRegisteredCompanyNumber = StringUtils.trim(partnerDataDto.getRegisteredCompanyNumber());
        var identificationRegistrationNumber = StringUtils.trim(identification.getRegistrationNumber());
        if (partnerRegisteredCompanyNumber != null && partnerRegisteredCompanyNumber.equalsIgnoreCase(identificationRegistrationNumber)) {
            partnerDataDto.setRegisteredCompanyNumber(null);
        }
    }

    private DataDto buildLimitedPartnershipData(Transaction transaction, PartnerDataDto partnerDataDto) {
        DataDto dataDto = new DataDto();
        dataDto.setPartnershipNumber(transaction.getCompanyNumber());
        dataDto.setPartnershipType(partnerDataDto.getPartnershipType());
        return dataDto;
    }

    public FilingApi generateLimitedPartnershipFiling(Transaction transaction) throws ServiceException {
        PartnershipDto partnershipDto = partnershipService.getLimitedPartnership(transaction);
        DataDto limitedPartnershipDataDto = partnershipDto.getData();

        if (shouldIncludeCompanyPreviousDetails(transaction, limitedPartnershipDataDto)) {
            CompanyProfileApi companyProfile = companyService.getCompanyProfile(transaction.getCompanyNumber());
            CompanyPreviousDetailsDto companyPreviousDetailsDto = new CompanyPreviousDetailsDto();
            companyPreviousDetailsDto.setCompanyName(companyProfile.getCompanyName());
            limitedPartnershipDataDto.setCompanyPreviousDetails(companyPreviousDetailsDto);
        }

        var filing = new FilingApi();

        Map<String, Object> data = new HashMap<>();

        data.put(LIMITED_PARTNERSHIP_FIELD, limitedPartnershipDataDto);

        String kind = filingKind.addSubKind(FilingMode.POST_TRANSITION.getDescription(), limitedPartnershipDataDto.getKind());
        filing.setKind(kind);
        setDescriptionFields(filing, transaction);
        setPaymentData(data, transaction);
        filing.setData(data);

        Cost cost = costsService.getPostTransitionLimitedPartnershipCost(transaction);
        addCostInFilingForRefundIfCostLinkExistsInResource(transaction, filing, cost);

        return filing;
    }

    private static void addCostInFilingForRefundIfCostLinkExistsInResource(Transaction transaction, FilingApi filing, Cost cost) {
        Resource resource = transaction.getResources().values().stream().toList().getFirst();
        String costLink = resource.getLinks().get(LINK_COSTS);
        if (costLink != null) {
            filing.setCost(cost.getAmount());
        }
    }

    private boolean shouldIncludeCompanyPreviousDetails(Transaction transaction, DataDto limitedPartnershipDataDto) {
        return FilingMode.DEFAULT.getDescription().equals(transaction.getFilingMode()) && PartnershipKind.UPDATE_PARTNERSHIP_NAME.getDescription().equals(limitedPartnershipDataDto.getKind());
    }

    /**
     * Populates the provided data map with payment information for the given transaction.
     * <p>
     * If a payment link exists in the transaction, retrieves the payment reference and payment method,
     * and adds them to the data map. If no payment link is present or payment cannot be retrieved,
     * the method returns without modifying the map.
     *
     * @param data        the map to populate with payment data
     * @param transaction the transaction containing payment link information
     * @throws ServiceException if an error occurs while retrieving payment information
     */
    private void setPaymentData(Map<String, Object> data, Transaction transaction) throws ServiceException {
        if (transaction.getLinks() == null || !StringUtils.isNotBlank(transaction.getLinks().getPayment())) {
            // Transaction has no payment link so no payment data to set
            return;
        }

        var paymentReference = transactionService.getPaymentReference(transaction.getLinks().getPayment());
        var payment = paymentService.getPayment(paymentReference);
        data.put(FILING_PAYMENT_REFERENCE, paymentReference);
        data.put(FILING_PAYMENT_METHOD, payment.getPaymentMethod());
    }
}
