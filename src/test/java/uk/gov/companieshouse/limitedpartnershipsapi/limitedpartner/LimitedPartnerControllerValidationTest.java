package uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import uk.gov.companieshouse.api.interceptor.TransactionInterceptor;
import uk.gov.companieshouse.api.model.transaction.Transaction;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.LimitedPartnerBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.builder.TransactionBuilder;
import uk.gov.companieshouse.limitedpartnershipsapi.config.JacksonConfig;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.GlobalExceptionHandler;
import uk.gov.companieshouse.limitedpartnershipsapi.exception.ServiceException;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.dao.LimitedPartnerDao;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.dao.LimitedPartnerDataDao;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.enums.ContributionSubTypes;
import uk.gov.companieshouse.limitedpartnershipsapi.limitedpartner.enums.Currency;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.PartnershipService;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.DataDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.dto.PartnershipDto;
import uk.gov.companieshouse.limitedpartnershipsapi.partnership.enums.PartnershipType;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.FilingMode;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.Nationality;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.CompanyService;
import uk.gov.companieshouse.limitedpartnershipsapi.shared.service.TransactionService;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.ValidationStatus;
import uk.gov.companieshouse.limitedpartnershipsapi.validator.posttransition.PostTransitionStrategyHandler;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasEntry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.FILING_KIND_LIMITED_PARTNER;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.ErrorMessages.INVALID_CHARACTERS_MESSAGE;
import static uk.gov.companieshouse.limitedpartnershipsapi.utils.Constants.URL_GET_LIMITED_PARTNER;

@ContextConfiguration(classes = {LimitedPartnerController.class, LimitedPartnerService.class, LimitedPartnerValidator.class, LimitedPartnerValidationStatus.class, LimitedPartnerMapperImpl.class, ValidationStatus.class, GlobalExceptionHandler.class})
@Import(JacksonConfig.class)
@WebMvcTest(controllers = {LimitedPartnerController.class})
class LimitedPartnerControllerValidationTest {

    private static final String TRANSACTION_ID = TransactionBuilder.TRANSACTION_ID;
    private static final String LIMITED_PARTNER_ID = LimitedPartnerBuilder.LIMITED_PARTNER_ID;

    private static final String BASE_URL = "/transactions/" + TRANSACTION_ID + "/limited-partnership/limited-partner";
    private static final String VALIDATE_STATUS_URL = BASE_URL + "/" + LIMITED_PARTNER_ID + "/validation-status";

    // PERSON
    private static final String JSON_CORRECT = """
            {
                "data": {
                  "forename": "Joe",
                  "surname": "Bloggs",
                  "date_of_birth": "2001-01-01",
                  "nationality1": "BRITISH",
                  "nationality2": null,
                  "contribution_currency_type": "GBP",
                  "contribution_currency_value": "15.00",
                  "contribution_sub_types": ["SHARES"]
                }
            }""";

    private static final String JSON_WITH_BELOW_MIN_FORENAME = "{ \"data\": { \"forename\": \"\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    private static final String JSON_WITH_ABOVE_MAX_FORENAME = "{ \"data\": { \"forename\": \"The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    private static final String JSON_WITH_BELOW_MIN_SURNAME = "{ \"data\": { \"forename\": \"Joe\", \"surname\": \"\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    private static final String JSON_WITH_ABOVE_MAX_SURNAME = "{ \"data\": { \"forename\": \"Joe\", \"surname\": \"The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null} }";

    private static final String JSON_WITH_ABOVE_MAX_FORMER_NAMES = "{ \"data\": { \"forename\": \"Joe\", \"former_names\": \"The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog The quick brown fox jumps over the lazy dog\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null} }";

    private static final String JSON_INVALID_FORENAME = "{ \"data\": { \"forename\": \"Жoe\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    private static final String JSON_INVALID_SURNAME = "{ \"data\": { \"forename\": \"Joe\", \"surname\": \"BloГГs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    private static final String JSON_INVALID_FORMER_NAMES = "{ \"data\": { \"forename\": \"Joe\", \"former_names\": \"ВЛАД\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    private static final String JSON_INVALID_NATIONALITY = "{ \"data\": { \"forename\": \"Joe\", \"former_names\": \"ВЛАД\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"ABSURDISTANI\", \"nationality2\": null } }";

    private static final String JSON_INVALID_SECOND_NATIONALITY = "{ \"data\": { \"forename\": \"Joe\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": \"Absurdistani\" } }";

    private static final String JSON_PERSON_MISSING_CAPITAL_CONTRIBUTION_TYPE = "{ \"data\": { \"forename\": \"Joe\", \"former_names\": \"\", \"surname\": \"Bloggs\", \"date_of_birth\": \"2001-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null, \"contribution_currency_type\":  \"GBP\", \"contribution_currency_value\": \"15.00\" } }";

    private static final String JSON_WITH_DATE_OF_BIRTH_OVER_150_YEARS_AGO = "{ \"data\": { \"forename\": \"Joe\", \"surname\": \"Bloggs\", \"date_of_birth\": \"1870-01-01\", \"nationality1\": \"BRITISH\", \"nationality2\": null } }";

    // LEGAL ENTITY
    private static final String JSON_LIMITED_LEGAL_ENTITY_CORRECT = """
            {
              "data": {
                "legal_entity_name": "My Company Name",
                "legal_form": "Form ABC",
                "governing_law": "Act of law",
                "entered_on_register": true,
                "legal_entity_register_name": "Register of somewhere",
                "legal_entity_registration_location": "Scotland",
                "registered_company_number": "12345678"
              }
            }""";

    private static final String JSON_LIMITED_LEGAL_ENTITY_INVALID_COUNTRY = """
            {
              "data": {
                "legal_entity_name": "My Company Name",
                "legal_form": "Form ABC",
                "governing_law": "Act of law",
                "entered_on_register": true,
                "legal_entity_register_name": "Register of somewhere",
                "legal_entity_registration_location": "Wrong Country",
                "registered_company_number": "12345678"
              }
            }""";

    private static final String JSON_LIMITED_LEGAL_ENTITY_ENTERED_ON_REGISTER_TRUE_AND_REGISTER_NAME_AND_NUMBER_NOT_PROVIDED = """
            {
              "data": {
                "legal_entity_name": "My Company Name",
                "legal_form": "Form ABC",
                "governing_law": "Act of law",
                "entered_on_register": true,
                "legal_entity_registration_location": "Scotland",
                "not_disqualified_statement_checked": true
              }
            }""";

    private static final String JSON_LIMITED_LEGAL_ENTITY_CORRECT_WITH_ENTERED_ON_REGISTER_FALSE = """
            {
              "data": {
                "legal_entity_name": "My Company Name",
                "legal_form": "Form ABC",
                "governing_law": "Act of law",
                "entered_on_register": false,
                "legal_entity_register_name": "Register of somewhere",
                "legal_entity_registration_location": "Scotland",
                "registered_company_number": "12345678"
              }
            }""";

    private HttpHeaders httpHeaders;
    private final Transaction transaction = new TransactionBuilder().withKindAndUri(
            FILING_KIND_LIMITED_PARTNER,
            URL_GET_LIMITED_PARTNER,
            LIMITED_PARTNER_ID
    ).build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LimitedPartnerRepository limitedPartnerRepository;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private TransactionInterceptor transactionInterceptor;

    @MockitoBean
    private PartnershipService partnershipService;

    @MockitoBean
    private CompanyService companyService;

    @MockitoBean
    private PostTransitionStrategyHandler postTransitionStrategyHandler;

    @BeforeEach
    void setUp() {
        httpHeaders = new HttpHeaders();
        httpHeaders.add("ERIC-Access-Token", "passthrough");
        httpHeaders.add("X-Request-Id", "123");
        httpHeaders.add("ERIC-Identity", "123");
    }

    @ParameterizedTest
    @CsvSource(value = {
            JSON_WITH_BELOW_MIN_FORENAME + "$ data.forename $ Forename must be greater than 1",
            JSON_WITH_ABOVE_MAX_FORENAME + "$ data.forename $ Forename must be less than 50",
            JSON_WITH_BELOW_MIN_SURNAME + "$ data.surname $ Last name must be greater than 1",
            JSON_WITH_ABOVE_MAX_SURNAME + "$ data.surname $ Last name must be less than 160",
            JSON_WITH_ABOVE_MAX_FORMER_NAMES + "$ data.formerNames $ Former names must be less than 160",
            JSON_INVALID_FORENAME + "$ data.forename $ Forename " + INVALID_CHARACTERS_MESSAGE,
            JSON_INVALID_SURNAME + "$ data.surname $ Last name " + INVALID_CHARACTERS_MESSAGE,
            JSON_INVALID_FORMER_NAMES + "$ data.formerNames $ Former names " + INVALID_CHARACTERS_MESSAGE,
            JSON_INVALID_NATIONALITY + "$ data.nationality1 $ First nationality must be valid",
            JSON_INVALID_SECOND_NATIONALITY + "$ data.nationality2 $ Second nationality must be valid",
            JSON_PERSON_MISSING_CAPITAL_CONTRIBUTION_TYPE + "$ contribution_sub_types $ At least one contribution type must be selected",
            JSON_WITH_DATE_OF_BIRTH_OVER_150_YEARS_AGO + "$ data.dateOfBirth $ Date of birth is too far in the past"
    }, delimiter = '$')
    void shouldReturn400(String body, String field, String errorMessage) throws Exception {
        mocks(true);

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.['errors'].['" + field + "']").value(errorMessage));
    }

    @Test
    void shouldReturn201() throws Exception {
        mocks(true);

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(JSON_CORRECT))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldTrimWhitespaceFromStringAndEnumValuesInRequestBody() throws Exception {
        mocks(true);

        String body = """
                {
                    "data": {
                      "forename": "  Joe ",
                      "surname": "\\tBloggs  ",
                      "date_of_birth": "2001-01-01",
                      "nationality1": " BRITISH ",
                      "contribution_currency_type": " GBP ",
                      "contribution_currency_value": " 15.00 ",
                      "contribution_sub_types": [" SHARES "]
                    }
                }""";

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<LimitedPartnerDao> captor = ArgumentCaptor.forClass(LimitedPartnerDao.class);
        verify(limitedPartnerRepository).insert(captor.capture());
        LimitedPartnerDataDao data = captor.getValue().getData();
        assertEquals("Joe", data.getForename());
        assertEquals("Bloggs", data.getSurname());
        assertEquals(Nationality.BRITISH.getDescription(), data.getNationality1());
        assertEquals(Currency.GBP, data.getContributionCurrencyType());
        assertEquals("15.00", data.getContributionCurrencyValue());
        assertEquals(List.of(ContributionSubTypes.SHARES), data.getContributionSubTypes());
    }

    @Test
    void shouldReturn400WhenForenameIsOnlyWhitespace() throws Exception {
        mocks(true);

        String body = JSON_CORRECT.replace("\"Joe\"", "\"   \"");

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.['errors'].['data.forename']").value("Forename must be greater than 1"));
    }

    @Test
    void shouldReturn201WhenCreatingLimitedPartnerLegalEntity() throws Exception {
        mocks(false);

        mockLimitedPartnershipService(PartnershipType.PFLP);

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(JSON_LIMITED_LEGAL_ENTITY_CORRECT))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturn201WhenCreatingLimitedPartnerLegalEntityWithEnteredOnRegisterFalseAndRegisterNameAndNumberProvided() throws Exception {
        mocks(false);
        mockLimitedPartnershipService(PartnershipType.PFLP);

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(JSON_LIMITED_LEGAL_ENTITY_CORRECT_WITH_ENTERED_ON_REGISTER_FALSE))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturn400WhenCreatingLimitedPartnerLegalEntityWithWrongCountry() throws Exception {
        mockLimitedPartnershipService(PartnershipType.PFLP);

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(JSON_LIMITED_LEGAL_ENTITY_INVALID_COUNTRY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.['errors'].['data.legalEntityRegistrationLocation']").value("Legal entity registration location must be valid"));
    }

    @Test
    void shouldReturn400WhenCreatingLimitedPartnerLegalEntityWithEnteredOnRegisterTrueAndRegisterNameAndNumberNotProvided() throws Exception {
        mockLimitedPartnershipService(PartnershipType.PFLP);

        mockMvc.perform(post(LimitedPartnerControllerValidationTest.BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .headers(httpHeaders)
                        .requestAttr("transaction", transaction)
                        .content(JSON_LIMITED_LEGAL_ENTITY_ENTERED_ON_REGISTER_TRUE_AND_REGISTER_NAME_AND_NUMBER_NOT_PROVIDED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.['errors'].['legal_entity_register_name']").value("Legal Entity Register Name is required when entered on register is true"))
                .andExpect(jsonPath("$.['errors'].['registered_company_number']").value("Registered Company Number is required when entered on register is true"));
    }

    @Nested
    class ValidatePartner {
        @Test
        void shouldReturn200IfNoErrors() throws Exception {
            mocks(true);

            mockMvc.perform(get(VALIDATE_STATUS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("is_valid").value("true"));
        }

        @Test
        void shouldReturn200AndErrorDetailsIfErrors() throws Exception {
            LimitedPartnerDao limitedPartnerDao = new LimitedPartnerBuilder().personDao();
            limitedPartnerDao.getData().setForename("");
            limitedPartnerDao.getData().setNationality1("UNKNOWN");

            mocks(limitedPartnerDao);

            mockMvc.perform(get(VALIDATE_STATUS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("is_valid").value("false"))
                    .andExpect(jsonPath("$.['errors']").value(containsInAnyOrder(
                            allOf(hasEntry("location", "data.forename"), hasEntry("error", "Forename must be greater than 1")),
                            allOf(hasEntry("location", "data.nationality1"), hasEntry("error", "First nationality must be valid"))
                    )));
        }

        @Test
        void shouldReturn404IfLimitedPartnerNotFound() throws Exception {
            when(limitedPartnerRepository.findById(LIMITED_PARTNER_ID)).thenReturn(Optional.empty());

            mockMvc.perform(get(VALIDATE_STATUS_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .characterEncoding(StandardCharsets.UTF_8)
                            .headers(httpHeaders)
                            .requestAttr("transaction", transaction)
                            .content(""))
                    .andExpect(status().isNotFound());
        }

    }

    @Nested
    class ValidatePartnerTransitionCapitalContributions {

        @ParameterizedTest
        @CsvSource({
                "LP, true", "LP, false",
                "SLP, true", "SLP, false",
                "PFLP, true", "PFLP, false",
                "SPFLP, true", "SPFLP, false"
        })
        void shouldReturnValidWhenNoContributionsProvided(PartnershipType partnershipType, boolean isPerson) throws Exception {
            LimitedPartnerDao limitedPartnerDao = transitionDao(partnershipType, isPerson);
            limitedPartnerDao.getData().setContributionCurrencyValue(null);
            limitedPartnerDao.getData().setContributionCurrencyType(null);
            limitedPartnerDao.getData().setContributionSubTypes(null);

            performValidationStatus()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("is_valid").value("true"));
        }

        @ParameterizedTest
        @CsvSource({"LP, true", "LP, false", "SLP, true", "SLP, false"})
        void shouldReturnValidWhenAllContributionsProvided(PartnershipType partnershipType, boolean isPerson) throws Exception {
            transitionDao(partnershipType, isPerson);

            performValidationStatus()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("is_valid").value("true"));
        }

        @ParameterizedTest
        @CsvSource({"LP, true", "LP, false", "SLP, true", "SLP, false"})
        void shouldReturnErrorsWhenOnlySomeContributionsProvided(PartnershipType partnershipType, boolean isPerson) throws Exception {
            LimitedPartnerDao limitedPartnerDao = transitionDao(partnershipType, isPerson);
            limitedPartnerDao.getData().setContributionCurrencyType(null);
            limitedPartnerDao.getData().setContributionSubTypes(null);

            performValidationStatus()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("is_valid").value("false"))
                    .andExpect(jsonPath("$.['errors']").value(containsInAnyOrder(
                            allOf(hasEntry("location", "contribution_currency_type"), hasEntry("error", "Contribution currency type is required")),
                            allOf(hasEntry("location", "contribution_sub_types"), hasEntry("error", "At least one contribution type must be selected"))
                    )));
        }

        @ParameterizedTest
        @CsvSource({"PFLP, true", "PFLP, false", "SPFLP, true", "SPFLP, false"})
        void shouldReturnErrorsWhenPrivateFundPartnershipHasContributions(PartnershipType partnershipType, boolean isPerson) throws Exception {
            transitionDao(partnershipType, isPerson);

            performValidationStatus()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("is_valid").value("false"))
                    .andExpect(jsonPath("$.['errors']").value(containsInAnyOrder(
                            allOf(hasEntry("location", "contribution_currency_value"), hasEntry("error", "Private fund partnerships cannot have a contribution currency value")),
                            allOf(hasEntry("location", "contribution_currency_type"), hasEntry("error", "Private fund partnerships cannot have a contribution currency type")),
                            allOf(hasEntry("location", "contribution_sub_types"), hasEntry("error", "Private fund partnerships cannot have a contribution"))
                    )));
        }

        private LimitedPartnerDao transitionDao(PartnershipType partnershipType, boolean isPerson) throws ServiceException {
            transaction.setFilingMode(FilingMode.TRANSITION.getDescription());

            LimitedPartnerDao limitedPartnerDao = isPerson ? new LimitedPartnerBuilder().personDao() : new LimitedPartnerBuilder().legalEntityDao();
            limitedPartnerDao.getData().setPartnershipType(partnershipType);

            mocks(limitedPartnerDao);

            return limitedPartnerDao;
        }

        private ResultActions performValidationStatus() throws Exception {
            return mockMvc.perform(get(VALIDATE_STATUS_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .characterEncoding(StandardCharsets.UTF_8)
                    .headers(httpHeaders)
                    .requestAttr("transaction", transaction)
                    .content(""));
        }
    }

    private void mocks(LimitedPartnerDao limitedPartnerDao) throws ServiceException {
        when(limitedPartnerRepository.insert((LimitedPartnerDao) any())).thenReturn(limitedPartnerDao);
        when(limitedPartnerRepository.save(any())).thenReturn(limitedPartnerDao);
        when(limitedPartnerRepository.findById(LIMITED_PARTNER_ID)).thenReturn(Optional.of(limitedPartnerDao));

        when(transactionService.isTransactionLinkedToResource(any(), any(), any())).thenReturn(true);

        mockLimitedPartnershipService(PartnershipType.LP);
    }

    private void mocks(Boolean isPerson) throws ServiceException {
        if (isPerson) {
            mocks(new LimitedPartnerBuilder().personDao());
        } else {
            mocks(new LimitedPartnerBuilder().legalEntityDao());
        }
    }

    private void mockLimitedPartnershipService(PartnershipType partnershipType) throws ServiceException {
        PartnershipDto partnershipDto = new PartnershipDto();
        DataDto dataDto = new DataDto();
        dataDto.setPartnershipType(partnershipType);
        partnershipDto.setData(dataDto);

        when(partnershipService.getLimitedPartnership(transaction)).thenReturn(partnershipDto);
    }
}
