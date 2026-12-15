import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;


    public final class Validator {
        private static  Pattern PHONE = Pattern.compile("^\\+?[0-9][0-9 \\-]{6,14}$");
        private static  Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

        private Validator() {
        }

        public static String requireNonBlank(String field, String value) throws InvalidInputException {
            if (value == null || value.trim().isEmpty()) {
                throw new InvalidInputException(field + " is required.");
            }
            return value.trim();
        }

        public static int parsePositiveInt(String field, String value) throws InvalidInputException {
            return parseIntInRange(field, value, 1, Integer.MAX_VALUE);
        }

        public static int parseIntInRange(String field, String value, int min, int max) throws InvalidInputException {
            String v = requireNonBlank(field, value);
            try {
                int n = Integer.parseInt(v);
                if (n < min || n > max) {
                    throw new InvalidInputException(field + " must be between " + min + " and "
                            + (max == Integer.MAX_VALUE ? "a large number" : String.valueOf(max)) + ".");
                }
                return n;
            } catch (NumberFormatException e) {
                throw new InvalidInputException(field + " must be a whole number (got '" + v + "').");
            }
        }

        public static boolean parseYesNo(String field, String value) throws InvalidInputException {
            String v = requireNonBlank(field, value).toLowerCase();
            if (v.equals("yes") || v.equals("y") || v.equals("true")) {
                return true;
            }
            if (v.equals("no") || v.equals("n") || v.equals("false")) {
                return false;
            }
            throw new InvalidInputException(field + " must be Yes or No (got '" + value.trim() + "').");
        }

        public static String validateLocation(String value) throws MissingLocationException {
            if (value == null || value.trim().isEmpty()) {
                throw new MissingLocationException("Location is missing. Please provide an approximate location.");
            }
            String v = value.trim();
            if (v.length() < 3) {
                throw new MissingLocationException("Location '" + v + "' is too short to be useful.");
            }
            return v;
        }

        public static void validateContact(String name, String phone, String email) throws InvalidInputException {
            requireNonBlank("Reporter name", name);
            boolean hasPhone = phone != null && !phone.trim().isEmpty();
            boolean hasEmail = email != null && !email.trim().isEmpty();
            if (!hasPhone && !hasEmail) {
                throw new InvalidInputException("Reporter contact details are required (phone or email).");
            }
            if (hasPhone && !PHONE.matcher(phone.trim()).matches()) {
                throw new InvalidInputException("Invalid phone number '" + phone.trim() + "'.");
            }
            if (hasEmail && !EMAIL.matcher(email.trim()).matches()) {
                throw new InvalidInputException("Invalid email address '" + email.trim() + "'.");
            }
        }


        public static List<String> splitList(String text, String regex) {
            List<String> out = new ArrayList<>();
            if (text == null) {
                return out;
            }
            for (String part : text.split(regex)) {
                String p = part.trim();
                if (!p.isEmpty()) {
                    out.add(p);
                }
            }
            return out;
        }


        public static List<String> parseRequirements(String text) {
            List<String> out = new ArrayList<>();
            for (String p : splitList(text, "[,;]")) {
                String l = p.toLowerCase();
                if (!l.equals("none") && !l.equals("n/a") && !l.equals("-")) {
                    out.add(p);
                }
            }
            return out;
        }
    }

