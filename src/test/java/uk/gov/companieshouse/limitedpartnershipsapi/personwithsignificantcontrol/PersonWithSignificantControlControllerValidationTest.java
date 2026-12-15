package uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import uk.gov.companieshouse.api.interceptor.TransactionInterceptor;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PartnershipBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.PersonWithSignificantControlBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.TransactionBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.config.JacksonConfig;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.GlobalExceptionHandler;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.PartnershipService;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dao.PersonWithSignificantControlDao;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.dao.PersonWithSignificantControlDataDao;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.enums.PersonWithSignificantControlType;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.IndividualPersonValidatorStrategy;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.OtherRegistrablePersonValidatorStrategy;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.PersonWithSignificantControlValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.ProtectedIndividualPersonValidatorStrategy;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.RelevantLegalEntityValidatorStrategy;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.UnknownTypeValidatorStrategy;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.natureofcontrol.NatureOfControlFirmValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.natureofcontrol.NatureOfControlIndividualValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.personwithsignificantcontrol.validator.natureofcontrol.NatureOfControlValidator;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Country;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.CompanyService;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.CostsService;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.TransactionService;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.ValidationStatus;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.INVALID_CHARACTERS_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL;

@ContextConfiguration(classes = {
    PersonWithSignificantControlController.class,
    PersonWithSignificantControlService.class,
    PersonWithSignificantControlValidationStatus.class,
    PersonWithSignificantControlDeletionService.class,
    ValidationStatus.class,
    PersonWithSignificantControlMapperImpl.class,
    GlobalExceptionHandler.class,
    PersonWithSignificantControlValidator.class,
    IndividualPersonValidatorStrategy.class,
    RelevantLegalEntityValidatorStrategy.class,
    OtherRegistrablePersonValidatorStrategy.class,
    ProtectedIndividualPersonValidatorStrategy.class,
    UnknownTypeValidatorStrategy.class,
    NatureOfControlValidator.class,
    NatureOfControlIndividualValidator.class,
    NatureOfControlFirmValidator.class}
)
@Import(JacksonConfig.class)
@WebMvcTest(controllers = {PersonWithSignificantControlController.class})
class PersonWithSignificantControlControllerValidationTest {

    private static final String PERSON_WITH_SIGNIFICANT_CONTROL_ID = PersonWithSignificantControlBuilder.PERSON_WITH_SIGNIFICANT_CONTROL_ID;
    private static final String TRANSACTION_ID = TransactionBuilder.TRANSACTION_ID;
    private static final String TOO_MANY_CHARS = "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyz";


    private static final String BASE_URL = "/transactions/" + TRANSACTION_ID + "/limited-partnership/person-with-significant-control";

    private HttpHeaders httpHeaders;
    private final Transaction transaction = new TransactionBuilder().withKindAndUri(
            FILING_KIND_PERSON_WITH_SIGNIFICANT_CONTROL,
            URL_GET_PERSON_WITH_SIGNIFICANT_CONTROL,
            PERSON_WITH_SIGNIFICANT_CONTROL_ID
    ).build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PersonWithSignificantControlRepository repository;

    @MockitoBean
    private PartnershipService partnershipService;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private TransactionInterceptor transactionInterceptor;

    @MockitoBean
    private CompanyService companyService;

    @MockitoBean
    private CostsService costsService;

    @BeforeEach
    void setUp() throws ServiceException {
        httpHeaders = new HttpHeaders();
        httpHeaders.add("ERIC-Access-Token", "passthrough");
        httpHeaders.add("X-Request-Id", "123");
        httpHeaders.add("ERIC-Identity", "123");

        when(partnershipService.getLimitedPartnership(transaction)).thenReturn(new PartnershipBuilder().buildDto());
    }

    @Nested
    class HasPersonWithSignificantControlFalse {
        private static final String JSON_RLE = """
            {
                "data": {
                    "kind": "limited-partnership#person-with-significant-control",
                    "type": "RELEVANT_LEGAL_ENTITY",
                    "legal_entity_name": "asasd",
                    "legal_form": "dsfs",
                    "governing_law": "sadsad",
                    "entered_on_register": false
                }
            }""";

        @Test
        void shouldReturn400AndNotCreatePscIfHasPersonWithSignificantControlIsFalse() throws Exception {
            PartnershipDto partnershipDto = new PartnershipBuilder().buildDto();
            partnershipDto.getData().setHasPersonWithSignificantControl(false);
            when(partnershipService.getLimitedPartnership(transaction)).thenReturn(partnershipDto);

            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(JSON_RLE))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['data.hasPersonWithSignificantControl']")
                            .value(PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR));

            verify(repository, never()).insert((PersonWithSignificantControlDao) any());
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(booleans = true)
        void shouldReturn201IfHasPersonWithSignificantControlIsNotFalse(Boolean hasPersonWithSignificantControl) throws Exception {
            mocksRle();
            PartnershipDto partnershipDto = new PartnershipBuilder().buildDto();
            partnershipDto.getData().setHasPersonWithSignificantControl(hasPersonWithSignificantControl);
            when(partnershipService.getLimitedPartnership(transaction)).thenReturn(partnershipDto);

            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(JSON_RLE))
                    .andExpect(status().isCreated());
        }
    }

    // RLE
    @Nested
    class RelevantLegalEntity {
        private static final String JSON_CORRECT_RLE = """
            {
                "data": {
                    "kind": "limited-partnership#person-with-significant-control",
                    "type": "RELEVANT_LEGAL_ENTITY",
                    "legal_entity_name": "asasd",
                    "legal_form": "dsfs",
                    "governing_law": "sadsad",
                    "entered_on_register": true,
                    "legal_entity_register_name": "REG NAME",
                    "legal_entity_registration_location": "Wales",
                    "registered_company_number": "12345"
                }
            }""";

        private static final String JSON_CORRECT_MANDATORY_ONLY_RLE = """
            {
                "data": {
                    "kind": "limited-partnership#person-with-significant-control",
                    "type": "RELEVANT_LEGAL_ENTITY",
                    "legal_entity_name": "asasd",
                    "legal_form": "dsfs",
                    "governing_law": "sadsad",
                    "entered_on_register": false
                }
            }""";

        private static final String JSON_CORRECT_MANDATORY_ONLY_RLE_WITH_REGISTER_DATA = """
                {
                    "data": {
                        "kind": "limited-partnership#person-with-significant-control",
                        "type": "RELEVANT_LEGAL_ENTITY",
                        "legal_entity_name": "asasd",
                        "legal_form": "dsfs",
                        "governing_law": "sadsad",
                        "entered_on_register": false,
                        "legal_entity_register_name": "REG NAME",
                        "legal_entity_registration_location": "Wales",
                        "registered_company_number": "12345"
                    }
                }""";

        private static final String JSON_UNKNOWN_TYPE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"\", \"legal_entity_name\": \"\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_NAME_IS_REQUIRED_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_NAME_IS_REQUIRED_NULL_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": null, \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_LEGAL_FORM_IS_REQUIRED_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"Smiths\", \"legal_form\": \"\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_LEGAL_FORM_IS_REQUIRED_NULL_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"Smiths\", \"legal_form\": null, \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_GOVERNING_LAW_IS_REQUIRED_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"Smiths\", \"legal_form\": \"ddds\", \"governing_law\": \"\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_GOVERNING_LAW_IS_REQUIRED_NULL_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"Smiths\", \"legal_form\": \"ddds\", \"governing_law\": null, \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_NAME_INVALID_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"§§\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_LEGAL_FORM_INVALID_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"§§§\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_GOVERNING_LAW_INVALID_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"aaa\", \"governing_law\": \"§§§\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_LEGAL_ENTITY_REGISTER_NAME_INVALID_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"aaa\", \"governing_law\": \"aaa\", \"legal_entity_register_name\": \"§§§\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_REGISTERED_COMPANY_NUMBER_INVALID_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"aaa\", \"governing_law\": \"aaa\", \"legal_entity_register_name\": \"aaa\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"§§\" }";
        private static final String JSON_INVALID_LEGAL_ENTITY_REGISTRATION_LOCATION_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"aaa\", \"governing_law\": \"aaa\", \"legal_entity_register_name\": \"aaa\", \"legal_entity_registration_location\": \"BOB\", \"registered_company_number\": \"aa\" }";
        private static final String JSON_NAME_IS_ABOVE_MAX_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"" + TOO_MANY_CHARS + "\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_LEGAL_FORM_IS_ABOVE_MAX_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"" + TOO_MANY_CHARS + "\", \"governing_law\": \"sadsad\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_GOVERNING_LAW_IS_ABOVE_MAX_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"aaa\", \"governing_law\": \"" + TOO_MANY_CHARS + "\", \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_LEGAL_ENTITY_REGISTER_NAME_IS_ABOVE_MAX_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"aaa\", \"governing_law\": \"ww\", \"legal_entity_register_name\": \"" + TOO_MANY_CHARS + "\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";
        private static final String JSON_REGISTERED_COMPANY_NUMBER_IS_ABOVE_MAX_CHARS_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"aaa\", \"governing_law\": \"ww\", \"legal_entity_register_name\": \"sss\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"" + TOO_MANY_CHARS + "\" }";
        private static final String JSON_UPDATE_ENTERED_ON_REGISTER_TRUE_NO_REGISTER_DATA_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"aaa\", \"governing_law\": \"ww\", \"entered_on_register\": true }";
        private static final String JSON_UPDATE_ENTERED_ON_REGISTER_FALSE_WITH_REGISTER_DATA_RLE = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"RELEVANT_LEGAL_ENTITY\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"aaa\", \"governing_law\": \"ww\", \"entered_on_register\": false, \"legal_entity_register_name\": \"REG NAME\", \"legal_entity_registration_location\": \"Wales\", \"registered_company_number\": \"12345\" }";

        @ParameterizedTest
        @ValueSource(strings = {JSON_CORRECT_RLE, JSON_CORRECT_MANDATORY_ONLY_RLE, JSON_CORRECT_MANDATORY_ONLY_RLE_WITH_REGISTER_DATA})
        void shouldReturn201_RLE(String jsonPayload) throws Exception {
            mocksRle();
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(jsonPayload))
                    .andExpect(status().isCreated());
        }

        @ParameterizedTest
        @CsvSource(value = {
                JSON_UNKNOWN_TYPE + "$ data.type $ Invalid person with significant control type specified",
                JSON_NAME_IS_REQUIRED_RLE + "$ data.legalEntityName $ Name is required",
                JSON_NAME_IS_REQUIRED_NULL_RLE + "$ data.legalEntityName $ Name is required",
                JSON_LEGAL_FORM_IS_REQUIRED_RLE + "$ data.legalForm $ Legal form is required",
                JSON_LEGAL_FORM_IS_REQUIRED_NULL_RLE + "$ data.legalForm $ Legal form is required",
                JSON_GOVERNING_LAW_IS_REQUIRED_RLE + "$ data.governingLaw $ Governing law is required",
                JSON_GOVERNING_LAW_IS_REQUIRED_NULL_RLE + "$ data.governingLaw $ Governing law is required",
                JSON_NAME_INVALID_CHARS_RLE + "$ data.legalEntityName $ Name " + INVALID_CHARACTERS_MESSAGE,
                JSON_LEGAL_FORM_INVALID_CHARS_RLE + "$ data.legalForm $ Legal form " + INVALID_CHARACTERS_MESSAGE,
                JSON_GOVERNING_LAW_INVALID_CHARS_RLE + "$ data.governingLaw $ Governing law " + INVALID_CHARACTERS_MESSAGE,
                JSON_LEGAL_ENTITY_REGISTER_NAME_INVALID_CHARS_RLE + "$ data.legalEntityRegisterName $ Legal entity register name " + INVALID_CHARACTERS_MESSAGE,
                JSON_REGISTERED_COMPANY_NUMBER_INVALID_CHARS_RLE + "$ data.registeredCompanyNumber $ Registered company number " + INVALID_CHARACTERS_MESSAGE,
                JSON_INVALID_LEGAL_ENTITY_REGISTRATION_LOCATION_RLE + "$ data.legalEntityRegistrationLocation $ Legal entity registration location must be valid",
                JSON_NAME_IS_ABOVE_MAX_CHARS_RLE + "$ data.legalEntityName $ Name " + "must be less than 160",
                JSON_LEGAL_FORM_IS_ABOVE_MAX_CHARS_RLE + "$ data.legalForm $ Legal form " + "must be less than 160",
                JSON_GOVERNING_LAW_IS_ABOVE_MAX_CHARS_RLE + "$ data.governingLaw $ Governing law " + "must be less than 160",
                JSON_LEGAL_ENTITY_REGISTER_NAME_IS_ABOVE_MAX_CHARS_RLE + "$ data.legalEntityRegisterName $ Legal entity register name " + "must be less than 160",
                JSON_REGISTERED_COMPANY_NUMBER_IS_ABOVE_MAX_CHARS_RLE + "$ data.registeredCompanyNumber $ Registered company number " + "must be less than 160"
        }, delimiter = '$')
        void shouldReturn400_create_RLE(String body, String field, String errorMessage) throws Exception {
            mocksRle();
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(String.format("{\"data\":%s}", body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
        }

        @Test
        void shouldTrimWhitespaceFromStringAndEnumValuesInRequestBody_RLE() throws Exception {
            mocksRle();

            String body = """
                {
                    "data": {
                        "kind": "limited-partnership#person-with-significant-control",
                        "type": " RELEVANT_LEGAL_ENTITY ",
                        "legal_entity_name": "  My Company ",
                        "legal_form": "\\tForm ABC ",
                        "governing_law": " Act of law  ",
                        "entered_on_register": true,
                        "legal_entity_register_name": " REG NAME ",
                        "legal_entity_registration_location": " Wales ",
                        "registered_company_number": " 12345 "
                    }
                }""";

            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(body))
                    .andExpect(status().isCreated());

            ArgumentCaptor<PersonWithSignificantControlDao> captor = ArgumentCaptor.forClass(PersonWithSignificantControlDao.class);
            verify(repository).insert(captor.capture());
            PersonWithSignificantControlDataDao data = captor.getValue().getData();
            assertEquals(PersonWithSignificantControlType.RELEVANT_LEGAL_ENTITY, data.getType());
            assertEquals("My Company", data.getLegalEntityName());
            assertEquals("Form ABC", data.getLegalForm());
            assertEquals("Act of law", data.getGoverningLaw());
            assertEquals("REG NAME", data.getLegalEntityRegisterName());
            assertEquals(Country.WALES.getDescription(), data.getLegalEntityRegistrationLocation());
            assertEquals("12345", data.getRegisteredCompanyNumber());
        }

        @Test
        void shouldReturn400WhenLegalEntityNameIsOnlyWhitespace_RLE() throws Exception {
            mocksRle();

            String body = JSON_CORRECT_RLE.replace("\"asasd\"", "\"   \"");

            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['data.legalEntityName']").value("Name is required"));
        }

        @Test
        void shouldReturn200_update_RLE_whenEnteredOnRegisterIsFalseAndRegisterDataSupplied() throws Exception {
            mocksRle();

            mockMvc.perform(patch(BASE_URL + "/" + PERSON_WITH_SIGNIFICANT_CONTROL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(JSON_UPDATE_ENTERED_ON_REGISTER_FALSE_WITH_REGISTER_DATA_RLE))
                    .andExpect(status().isOk());
        }

        @ParameterizedTest
        @CsvSource(value = {
                JSON_NAME_IS_REQUIRED_RLE + "$ data.legalEntityName $ Name is required",
                JSON_LEGAL_FORM_IS_REQUIRED_RLE + "$ data.legalForm $ Legal form is required",
                JSON_GOVERNING_LAW_IS_REQUIRED_RLE + "$ data.governingLaw $ Governing law is required",
                JSON_NAME_INVALID_CHARS_RLE + "$ data.legalEntityName $ Name " + INVALID_CHARACTERS_MESSAGE,
                JSON_LEGAL_FORM_INVALID_CHARS_RLE + "$ data.legalForm $ Legal form " + INVALID_CHARACTERS_MESSAGE,
                JSON_GOVERNING_LAW_INVALID_CHARS_RLE + "$ data.governingLaw $ Governing law " + INVALID_CHARACTERS_MESSAGE,
                JSON_LEGAL_ENTITY_REGISTER_NAME_INVALID_CHARS_RLE + "$ data.legalEntityRegisterName $ Legal entity register name " + INVALID_CHARACTERS_MESSAGE,
                JSON_REGISTERED_COMPANY_NUMBER_INVALID_CHARS_RLE + "$ data.registeredCompanyNumber $ Registered company number " + INVALID_CHARACTERS_MESSAGE,
                JSON_INVALID_LEGAL_ENTITY_REGISTRATION_LOCATION_RLE + "$ data.legalEntityRegistrationLocation $ Legal entity registration location must be valid",
                JSON_NAME_IS_ABOVE_MAX_CHARS_RLE + "$ data.legalEntityName $ Name " + "must be less than 160",
                JSON_LEGAL_FORM_IS_ABOVE_MAX_CHARS_RLE + "$ data.legalForm $ Legal form " + "must be less than 160",
                JSON_GOVERNING_LAW_IS_ABOVE_MAX_CHARS_RLE + "$ data.governingLaw $ Governing law " + "must be less than 160",
                JSON_LEGAL_ENTITY_REGISTER_NAME_IS_ABOVE_MAX_CHARS_RLE + "$ data.legalEntityRegisterName $ Legal entity register name " + "must be less than 160",
                JSON_REGISTERED_COMPANY_NUMBER_IS_ABOVE_MAX_CHARS_RLE + "$ data.registeredCompanyNumber $ Registered company number " + "must be less than 160"
        }, delimiter = '$')
        void shouldReturn400_update_RLE(String body, String field, String errorMessage) throws Exception {
            mocksRle();
            mockMvc.perform(patch(BASE_URL + "/" + PERSON_WITH_SIGNIFICANT_CONTROL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
        }

        @Test
        void shouldReturn400_update_RLE_whenEnteredOnRegisterIsTrueAndNoRegisterDataSupplied() throws Exception {
            PersonWithSignificantControlDao relevantLegalEntityDao = new PersonWithSignificantControlBuilder()
                    .withEnteredOnRegister(true)
                    .withLegalEntityRegisterName(null)
                    .withRegisteredCompanyNumber(null)
                    .relevantLegalEntityDao();

            relevantLegalEntityDao.getData().setLegalEntityRegistrationLocation(null);

            mocksPsc(relevantLegalEntityDao);

            mockMvc.perform(patch(BASE_URL + "/" + PERSON_WITH_SIGNIFICANT_CONTROL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(JSON_UPDATE_ENTERED_ON_REGISTER_TRUE_NO_REGISTER_DATA_RLE))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors']['data.legalEntityRegistrationLocation']").value("Legal Entity Registration Location is required when entered on register is true"))
                    .andExpect(jsonPath("$.['errors']['data.legalEntityRegisterName']").value("Legal Entity Register Name is required when entered on register is true"))
                    .andExpect(jsonPath("$.['errors']['data.registeredCompanyNumber']").value("Registered Company Number is required when entered on register is true"));
        }
    }

    // ORP
    @Nested
    class OtherRegistrablePerson {
        private static final String JSON_CORRECT_ORP = """
            {
                "data": {
                    "kind": "limited-partnership#person-with-significant-control",
                    "type": "OTHER_REGISTRABLE_PERSON",
                    "legal_entity_name": "asasd",
                    "legal_form": "dsfs",
                    "governing_law": "sadsad"
                }
            }""";

        private static final String JSON_NAME_IS_REQUIRED_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\"}";
        private static final String JSON_NAME_IS_REQUIRED_NULL_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": null, \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\"}";
        private static final String JSON_LEGAL_FORM_IS_REQUIRED_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"Smiths\", \"legal_form\": \"\", \"governing_law\": \"sadsad\"}";
        private static final String JSON_LEGAL_FORM_IS_REQUIRED_NULL_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"Smiths\", \"legal_form\": null, \"governing_law\": \"sadsad\" }";
        private static final String JSON_GOVERNING_LAW_IS_REQUIRED_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"Smiths\", \"legal_form\": \"ddds\", \"governing_law\": \"\" }";
        private static final String JSON_GOVERNING_LAW_IS_REQUIRED_NULL_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"Smiths\", \"legal_form\": \"ddds\", \"governing_law\": null }";
        private static final String JSON_NAME_INVALID_CHARS_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"§§\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\"}";
        private static final String JSON_LEGAL_FORM_INVALID_CHARS_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"§§§\", \"governing_law\": \"sadsad\"}";
        private static final String JSON_GOVERNING_LAW_INVALID_CHARS_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"aaa\", \"legal_form\": \"aaa\", \"governing_law\": \"§§§\"}";
        private static final String JSON_NAME_IS_ABOVE_MAX_CHARS_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"" + TOO_MANY_CHARS + "\", \"legal_form\": \"dsfs\", \"governing_law\": \"sadsad\" }";
        private static final String JSON_LEGAL_FORM_IS_ABOVE_MAX_CHARS_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"" + TOO_MANY_CHARS + "\", \"governing_law\": \"sadsad\" }";
        private static final String JSON_GOVERNING_LAW_IS_ABOVE_MAX_CHARS_ORP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"OTHER_REGISTRABLE_PERSON\", \"legal_entity_name\": \"aaaa\", \"legal_form\": \"aaa\", \"governing_law\": \"" + TOO_MANY_CHARS + "\" }";

        @Test
        void shouldReturn201_ORP() throws Exception {
            mocksOrp();
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(JSON_CORRECT_ORP))
                    .andExpect(status().isCreated());
        }

        @ParameterizedTest
        @CsvSource(value = {
                JSON_NAME_IS_REQUIRED_ORP + "$ data.legalEntityName $ Name is required",
                JSON_NAME_IS_REQUIRED_NULL_ORP + "$ data.legalEntityName $ Name is required",
                JSON_LEGAL_FORM_IS_REQUIRED_ORP + "$ data.legalForm $ Legal form is required",
                JSON_LEGAL_FORM_IS_REQUIRED_NULL_ORP + "$ data.legalForm $ Legal form is required",
                JSON_GOVERNING_LAW_IS_REQUIRED_ORP + "$ data.governingLaw $ Governing law is required",
                JSON_GOVERNING_LAW_IS_REQUIRED_NULL_ORP + "$ data.governingLaw $ Governing law is required",
                JSON_NAME_INVALID_CHARS_ORP + "$ data.legalEntityName $ Name " + INVALID_CHARACTERS_MESSAGE,
                JSON_LEGAL_FORM_INVALID_CHARS_ORP + "$ data.legalForm $ Legal form " + INVALID_CHARACTERS_MESSAGE,
                JSON_GOVERNING_LAW_INVALID_CHARS_ORP + "$ data.governingLaw $ Governing law " + INVALID_CHARACTERS_MESSAGE,
                JSON_NAME_IS_ABOVE_MAX_CHARS_ORP + "$ data.legalEntityName $ Name " + "must be less than 160",
                JSON_LEGAL_FORM_IS_ABOVE_MAX_CHARS_ORP + "$ data.legalForm $ Legal form " + "must be less than 160",
                JSON_GOVERNING_LAW_IS_ABOVE_MAX_CHARS_ORP + "$ data.governingLaw $ Governing law " + "must be less than 160"
        }, delimiter = '$')
        void shouldReturn400_create_ORP(String body, String field, String errorMessage) throws Exception {
            mocksOrp();
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(String.format("{\"data\":%s}", body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
        }

        @ParameterizedTest
        @CsvSource(value = {
                JSON_NAME_IS_REQUIRED_ORP + "$ data.legalEntityName $ Name is required",
                JSON_LEGAL_FORM_IS_REQUIRED_ORP + "$ data.legalForm $ Legal form is required",
                JSON_GOVERNING_LAW_IS_REQUIRED_ORP + "$ data.governingLaw $ Governing law is required",
                JSON_NAME_INVALID_CHARS_ORP + "$ data.legalEntityName $ Name " + INVALID_CHARACTERS_MESSAGE,
                JSON_LEGAL_FORM_INVALID_CHARS_ORP + "$ data.legalForm $ Legal form " + INVALID_CHARACTERS_MESSAGE,
                JSON_GOVERNING_LAW_INVALID_CHARS_ORP + "$ data.governingLaw $ Governing law " + INVALID_CHARACTERS_MESSAGE,
                JSON_NAME_IS_ABOVE_MAX_CHARS_ORP + "$ data.legalEntityName $ Name " + "must be less than 160",
                JSON_LEGAL_FORM_IS_ABOVE_MAX_CHARS_ORP + "$ data.legalForm $ Legal form " + "must be less than 160",
                JSON_GOVERNING_LAW_IS_ABOVE_MAX_CHARS_ORP + "$ data.governingLaw $ Governing law " + "must be less than 160"
        }, delimiter = '$')
        void shouldReturn400_update_ORP(String body, String field, String errorMessage) throws Exception {
            mocksOrp();
            mockMvc.perform(patch(BASE_URL + "/" + PERSON_WITH_SIGNIFICANT_CONTROL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
        }
    }

    @Nested
    class IndividualPerson {
        private static final String JSON_CORRECT_IP = """
            {
                "data": {
                    "kind": "limited-partnership#person-with-significant-control",
                    "type": "INDIVIDUAL_PERSON",
                    "consent_checked" : "true",
                    "forename": "asasd",
                    "surname": "dsfs",
                    "date_of_birth": "1956-05-05",
                    "nationality1": "English",
                    "nationality2": "French"
                }
            }""";

        private static final String JSON_CORRECT_MANDATORY_ONLY_IP = """
            {
                "data": {
                    "kind": "limited-partnership#person-with-significant-control",
                    "type": "INDIVIDUAL_PERSON",
                    "consent_checked" : "true",
                    "forename": "asasd",
                    "surname": "dsfs",
                    "date_of_birth": "1956-05-05",
                    "nationality1": "English"
                }
            }""";

        private static final String JSON_CONSENT_IS_REQUIRED_FALSE_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"false\", \"title\": \"Mr\", \"forename\": \"Fred\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_CONSENT_IS_REQUIRED_NULL_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : null, \"title\": \"Mr\", \"forename\": \"Fred\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_FORENAME_IS_REQUIRED_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_SURNAME_IS_REQUIRED_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_DATE_OF_BIRTH_IS_REQUIRED_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"Smith\", \"date_of_birth\": null, \"nationality1\": \"English\" }";
        private static final String JSON_NATIONALITY1_IS_REQUIRED_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"Smith\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": null }";
        private static final String JSON_TITLE_INVALID_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"§§§§\", \"forename\": \"Fred\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_FORENAME_INVALID_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"§§§\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_FORMER_NAMES_INVALID_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"former_names\": \"§§§\", \"surname\": \"Smith\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_MIDDLE_NAMES_INVALID_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Fred\", \"middle_names\": \"§§§\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_SURNAME_INVALID_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"§§§\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_NATIONALITY1_INVALID_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"Smith\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"§§§\" }";
        private static final String JSON_NATIONALITY2_INVALID_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"Smith\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\", \"nationality2\": \"§§§\" }";
        private static final String JSON_NATIONALITIES_SAME_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"Smith\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\", \"nationality2\": \"English\" }";
        private static final String JSON_TITLE_IS_ABOVE_MAX_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"" + TOO_MANY_CHARS + "\", \"forename\": \"Fred\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_FORENAME_IS_ABOVE_MAX_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"" + TOO_MANY_CHARS + "\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_MIDDLE_NAMES_IS_ABOVE_MAX_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Fred\", \"middle_names\": \"" + TOO_MANY_CHARS + "\", \"surname\": \"dsfs\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_SURNAME_IS_ABOVE_MAX_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"surname\": \"" + TOO_MANY_CHARS + "\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_FORMER_NAMES_IS_ABOVE_MAX_CHARS_IP = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Bob\", \"former_names\": \"" + TOO_MANY_CHARS + "\", \"surname\": \"Smith\", \"date_of_birth\": \"1956-05-05\", \"nationality1\": \"English\" }";
        private static final String JSON_DATE_OF_BIRTH_OVER_150_YEARS_AGO = "{ \"kind\": \"limited-partnership#person-with-significant-control\", \"type\": \"INDIVIDUAL_PERSON\", \"consent_checked\" : \"true\", \"title\": \"Mr\", \"forename\": \"Fred\", \"surname\": \"dsfs\", \"date_of_birth\": \"1870-05-05\", \"nationality1\": \"English\" }";

        @ParameterizedTest
        @ValueSource(strings = {JSON_CORRECT_IP, JSON_CORRECT_MANDATORY_ONLY_IP})
        void shouldReturn201_IP(String jsonPayload) throws Exception {
            mocksIp();
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(jsonPayload))
                    .andExpect(status().isCreated());
        }

        @ParameterizedTest
        @CsvSource(value = {
                JSON_CONSENT_IS_REQUIRED_FALSE_IP + "$ data.consentChecked $ Consent must be checked",
                JSON_CONSENT_IS_REQUIRED_NULL_IP + "$ data.consentChecked $ Consent must be checked",
                JSON_FORENAME_IS_REQUIRED_IP + "$ data.forename $ Forename is required",
                JSON_SURNAME_IS_REQUIRED_IP + "$ data.surname $ Surname is required",
                JSON_DATE_OF_BIRTH_IS_REQUIRED_IP + "$ data.dateOfBirth $ Date of birth is required",
                JSON_NATIONALITY1_IS_REQUIRED_IP + "$ data.nationality1 $ First nationality is required",
                JSON_TITLE_INVALID_CHARS_IP + "$ data.title $ Title " + INVALID_CHARACTERS_MESSAGE,
                JSON_FORENAME_INVALID_CHARS_IP + "$ data.forename $ Forename " + INVALID_CHARACTERS_MESSAGE,
                JSON_MIDDLE_NAMES_INVALID_CHARS_IP + "$ data.middleNames $ Middle names " + INVALID_CHARACTERS_MESSAGE,
                JSON_SURNAME_INVALID_CHARS_IP + "$ data.surname $ Surname " + INVALID_CHARACTERS_MESSAGE,
                JSON_FORMER_NAMES_INVALID_CHARS_IP + "$ data.formerNames $ Former names " + INVALID_CHARACTERS_MESSAGE,
                JSON_NATIONALITY1_INVALID_IP + "$ data.nationality1 $ First nationality must be valid",
                JSON_NATIONALITY2_INVALID_IP + "$ data.nationality2 $ Second nationality must be valid",
                JSON_NATIONALITIES_SAME_IP + "$ data.nationality2 $ Second nationality must be different from the first",
                JSON_TITLE_IS_ABOVE_MAX_CHARS_IP + "$ data.title $ Title must be less than 50",
                JSON_FORENAME_IS_ABOVE_MAX_CHARS_IP + "$ data.forename $ Forename must be less than 50",
                JSON_MIDDLE_NAMES_IS_ABOVE_MAX_CHARS_IP + "$ data.middleNames $ Middle names must be less than 50",
                JSON_SURNAME_IS_ABOVE_MAX_CHARS_IP + "$ data.surname $ Surname must be less than 160",
                JSON_FORMER_NAMES_IS_ABOVE_MAX_CHARS_IP + "$ data.formerNames $ Former names must be less than 160",
                JSON_DATE_OF_BIRTH_OVER_150_YEARS_AGO + "$ data.dateOfBirth $ Date of birth is too far in the past"
        }, delimiter = '$')
        void shouldReturn400_create_IP(String body, String field, String errorMessage) throws Exception {
            mocksIp();
            mockMvc.perform(post(BASE_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(String.format("{\"data\":%s}", body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
        }

        @ParameterizedTest
        @CsvSource(value = {
                JSON_CONSENT_IS_REQUIRED_FALSE_IP + "$ data.consentChecked $ Consent must be checked",
                JSON_FORENAME_IS_REQUIRED_IP + "$ data.forename $ Forename is required",
                JSON_SURNAME_IS_REQUIRED_IP + "$ data.surname $ Surname is required",
                JSON_TITLE_INVALID_CHARS_IP + "$ data.title $ Title " + INVALID_CHARACTERS_MESSAGE,
                JSON_FORENAME_INVALID_CHARS_IP + "$ data.forename $ Forename " + INVALID_CHARACTERS_MESSAGE,
                JSON_MIDDLE_NAMES_INVALID_CHARS_IP + "$ data.middleNames $ Middle names " + INVALID_CHARACTERS_MESSAGE,
                JSON_SURNAME_INVALID_CHARS_IP + "$ data.surname $ Surname " + INVALID_CHARACTERS_MESSAGE,
                JSON_FORMER_NAMES_INVALID_CHARS_IP + "$ data.formerNames $ Former names " + INVALID_CHARACTERS_MESSAGE,
                JSON_NATIONALITY1_INVALID_IP + "$ data.nationality1 $ First nationality must be valid",
                JSON_NATIONALITY2_INVALID_IP + "$ data.nationality2 $ Second nationality must be valid",
                JSON_NATIONALITIES_SAME_IP + "$ data.nationality2 $ Second nationality must be different from the first",
                JSON_TITLE_IS_ABOVE_MAX_CHARS_IP + "$ data.title $ Title must be less than 50",
                JSON_FORENAME_IS_ABOVE_MAX_CHARS_IP + "$ data.forename $ Forename must be less than 50",
                JSON_MIDDLE_NAMES_IS_ABOVE_MAX_CHARS_IP + "$ data.middleNames $ Middle names must be less than 50",
                JSON_SURNAME_IS_ABOVE_MAX_CHARS_IP + "$ data.surname $ Surname must be less than 160",
                JSON_FORMER_NAMES_IS_ABOVE_MAX_CHARS_IP + "$ data.formerNames $ Former names must be less than 160",
                JSON_DATE_OF_BIRTH_OVER_150_YEARS_AGO + "$ data.dateOfBirth $ Date of birth is too far in the past"
        }, delimiter = '$')
        void shouldReturn400_update_IP(String body, String field, String errorMessage) throws Exception {
            mocksIp();
            mockMvc.perform(patch(BASE_URL + "/" + PERSON_WITH_SIGNIFICANT_CONTROL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
        }
    }

    private void mocksPsc(PersonWithSignificantControlDao personWithSignificantControlDao) {
        when(repository.insert((PersonWithSignificantControlDao) any())).thenReturn(personWithSignificantControlDao);
        when(repository.save(any())).thenReturn(personWithSignificantControlDao);
        when(repository.findById(PERSON_WITH_SIGNIFICANT_CONTROL_ID)).thenReturn(Optional.of(personWithSignificantControlDao));

        when(transactionService.isTransactionLinkedToResource(any(), any(), any())).thenReturn(true);
    }

    private void mocksRle() {
        PersonWithSignificantControlDao personWithSignificantControlDao = new PersonWithSignificantControlBuilder().relevantLegalEntityDao();
        mocksPsc(personWithSignificantControlDao);
    }

    private void mocksOrp() {
        PersonWithSignificantControlDao personWithSignificantControlDao = new PersonWithSignificantControlBuilder().otherRegistrablePersonDao();
        mocksPsc(personWithSignificantControlDao);
    }

    private void mocksIp() {
        PersonWithSignificantControlDao personWithSignificantControlDao = new PersonWithSignificantControlBuilder().individualPersonDao();
        mocksPsc(personWithSignificantControlDao);
    }
}
