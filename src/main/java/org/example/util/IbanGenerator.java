package org.example.util;

import org.hibernate.validator.internal.metadata.PredefinedScopeBeanMetaDataManager;

import java.math.BigInteger;
import java.security.SecureRandom;

public class IbanGenerator {
    private static final String COUNTRY_CODE = "BG";
    private static final String BANK_CODE = "PLNK";
    private static final String BRANCH_CODE = "9999";
    private static final SecureRandom RANDOM = new SecureRandom();

    private IbanGenerator(){

    }

    public static String generateBulgarianIban(){
        StringBuilder accountNumber = new StringBuilder(10);
        for (int i = 0; i < 10; i++){
            accountNumber.append(RANDOM.nextInt(10));
        }

        String bban = BANK_CODE + BRANCH_CODE + accountNumber;
        String checkDigits = calculateCheckDigits(COUNTRY_CODE, bban);

        return COUNTRY_CODE + checkDigits + bban;
    }

    private static String calculateCheckDigits(String countryCode, String bban){
        String rearranged = bban + countryCode + "00";
        StringBuilder numericString = new StringBuilder();

        for(char ch : rearranged.toCharArray()){
            if(Character.isDigit(ch)){
                numericString.append(ch);
            } else {
                numericString.append(Character.getNumericValue(ch));
            }
        }

        BigInteger bigInt = new BigInteger(numericString.toString());
        int remainder = bigInt.mod(BigInteger.valueOf(97)).intValue();
        int checkDigitValue = 98 - remainder;

        return String.format("%02d", checkDigitValue);
    }
}
