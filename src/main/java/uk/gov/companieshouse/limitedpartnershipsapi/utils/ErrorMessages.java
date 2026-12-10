package uk.gov.companieshouse.limitedpartnershipsapi.utils;

public class ErrorMessages {

    private ErrorMessages() {
        // Private constructor to prevent instantiation
    }

    public static final String MIN_SIZE_MESSAGE = "must be greater than {min}";
    public static final String MAX_SIZE_MESSAGE = "must be less than {max}";
    public static final String REG_EXP_FOR_ALLOWED_CHARACTERS = "^[-,.:; 0-9A-Z&@$£¥€'\"«»?!/\\\\()\\[\\]{}<>*=#%+ÀÁÂÃÄÅĀĂĄÆǼÇĆĈĊČÞĎÐÈÉÊËĒĔĖĘĚĜĞĠĢĤĦÌÍÎÏĨĪĬĮİĴĶĹĻĽĿŁÑŃŅŇŊÒÓÔÕÖØŌŎŐǾŒŔŖŘŚŜŞŠŢŤŦÙÚÛÜŨŪŬŮŰŲŴẀẂẄỲÝŶŸŹŻŽa-zſƒǺàáâãäåāăąæǽçćĉċčþďðèéêëēĕėęěĝģğġĥħìíîïĩīĭįĵķĺļľŀłñńņňŋòóôõöøōŏőǿœŕŗřśŝşšţťŧùúûüũūŭůűųŵẁẃẅỳýŷÿźżž]*$";
    public static final String HAS_PSC_FALSE_WITH_EXISTING_PSCS_ERROR = "Has person with significant control cannot be false when persons with significant control have already been added";
    public static final String PSC_CANNOT_BE_ADDED_WHEN_HAS_PSC_FALSE_ERROR = "Persons with significant control cannot be added when has person with significant control is false";
    public static final String INVALID_CHARACTERS_MESSAGE = "must only include letters a to z, numbers and common special characters such as hyphens, spaces and apostrophes";

}
