package com.smartscanner.utils;

import com.google.mlkit.vision.barcode.common.Barcode;

/**
 * Utility class for barcode-related operations.
 */
public class BarcodeUtils {
    
    /**
     * Gets a user-friendly string representation of the barcode format.
     *
     * @param format The barcode format constant from Barcode class
     * @return A user-friendly string representing the barcode format
     */
    public static String getBarcodeType(int format) {
        switch (format) {
            case Barcode.FORMAT_QR_CODE: 
                return "QR Code";
            case Barcode.FORMAT_EAN_13: 
                return "EAN-13";
            case Barcode.FORMAT_EAN_8: 
                return "EAN-8";
            case Barcode.FORMAT_UPC_A: 
                return "UPC-A";
            case Barcode.FORMAT_UPC_E: 
                return "UPC-E";
            case Barcode.FORMAT_CODE_39: 
                return "Code 39";
            case Barcode.FORMAT_CODE_93: 
                return "Code 93";
            case Barcode.FORMAT_CODE_128: 
                return "Code 128";
            case Barcode.FORMAT_ITF: 
                return "ITF";
            case Barcode.FORMAT_CODABAR: 
                return "Codabar";
            case Barcode.FORMAT_PDF417: 
                return "PDF417";
            case Barcode.FORMAT_AZTEC: 
                return "Aztec";
            case Barcode.FORMAT_DATA_MATRIX: 
                return "Data Matrix";
            default: 
                return "Barcode";
        }
    }
    
    /**
     * Generates a title for the scan based on the barcode content and type.
     *
     * @param barcode The barcode object
     * @return A generated title for the scan
     */
    public static String generateScanTitle(Barcode barcode) {
        if (barcode == null || barcode.getRawValue() == null) {
            return "Scanned Item";
        }
        
        String type = getBarcodeType(barcode.getFormat());
        String value = barcode.getRawValue();
        
        // Generate title based on barcode type
        switch (barcode.getValueType()) {
            case Barcode.TYPE_URL:
                return "Website Link";
            case Barcode.TYPE_EMAIL:
                return "Email Address";
            case Barcode.TYPE_PHONE:
                return "Phone Number";
            case Barcode.TYPE_CONTACT_INFO:
                return "Contact: " + (barcode.getContactInfo() != null ? 
                       barcode.getContactInfo().getName().getFormattedName() : "Contact");
            case Barcode.TYPE_WIFI:
                return "WiFi: " + (barcode.getWifi() != null ? barcode.getWifi().getSsid() : "WiFi");
            case Barcode.TYPE_GEO:
                return "Location";
            case Barcode.TYPE_CALENDAR_EVENT:
                return "Calendar Event";
            case Barcode.TYPE_DRIVER_LICENSE:
                return "Driver's License";
            default:
                // For product barcodes, use the type and first few characters
                return type + (value.length() > 5 ? 
                       " - " + value.substring(0, Math.min(5, value.length())) + "..." : 
                       " - " + value);
        }
    }
    
    /**
     * Formats the barcode value for display based on its type.
     *
     * @param barcode The barcode to format
     * @return A formatted string representation of the barcode value
     */
    public static String formatBarcodeValue(Barcode barcode) {
        if (barcode == null) {
            return "";
        }
        
        String rawValue = barcode.getRawValue();
        if (rawValue == null) {
            return "";
        }
        
        // Format based on barcode type
        switch (barcode.getValueType()) {
            case Barcode.TYPE_URL:
                return barcode.getUrl() != null ? barcode.getUrl().getUrl() : rawValue;
                
            case Barcode.TYPE_EMAIL:
                if (barcode.getEmail() != null) {
                    StringBuilder emailText = new StringBuilder();
                    emailText.append("Email: ").append(barcode.getEmail().getAddress());
                    if (barcode.getEmail().getSubject() != null) {
                        emailText.append("\nSubject: ").append(barcode.getEmail().getSubject());
                    }
                    if (barcode.getEmail().getBody() != null) {
                        emailText.append("\n").append(barcode.getEmail().getBody());
                    }
                    return emailText.toString();
                }
                break;
                
            case Barcode.TYPE_PHONE:
                return barcode.getPhone() != null ? 
                       "Phone: " + barcode.getPhone().getNumber() : 
                       rawValue;
                       
            case Barcode.TYPE_CONTACT_INFO:
                if (barcode.getContactInfo() != null) {
                    Barcode.ContactInfo contact = barcode.getContactInfo();
                    StringBuilder contactText = new StringBuilder();
                    
                    // Name
                    if (contact.getName() != null) {
                        contactText.append(contact.getName().getFormattedName()).append("\n");
                    }
                    
                    // Organization
                    if (contact.getOrganization() != null) {
                        contactText.append(contact.getOrganization()).append("\n");
                    }
                    
                    // Phone numbers
                    if (contact.getPhones() != null) {
                        for (Barcode.Phone phone : contact.getPhones()) {
                            contactText.append("Phone: ").append(phone.getNumber());
                            if (phone.getType() != Barcode.Phone.TYPE_UNKNOWN) {
                                contactText.append(" (").append(getPhoneTypeString(phone.getType())).append(")");
                            }
                            contactText.append("\n");
                        }
                    }
                    
                    // Emails
                    if (contact.getEmails() != null) {
                        for (Barcode.Email email : contact.getEmails()) {
                            contactText.append("Email: ").append(email.getAddress())
                                    .append(" (").append(getEmailTypeString(email.getType())).append(")\n");
                        }
                    }
                    
                    // Addresses
                    if (contact.getAddresses() != null) {
                        for (Barcode.Address address : contact.getAddresses()) {
                            contactText.append("Address: ");
                            for (String line : address.getAddressLines()) {
                                contactText.append(line).append(", ");
                            }
                            // Remove trailing comma and space
                            if (contactText.length() > 0) {
                                contactText.setLength(contactText.length() - 2);
                            }
                            contactText.append("\n");
                        }
                    }
                    
                    // URLs
                    if (contact.getUrls() != null) {
                        for (String url : contact.getUrls()) {
                            contactText.append("URL: ").append(url).append("\n");
                        }
                    }
                    
                    return contactText.toString().trim();
                }
                break;
                
            case Barcode.TYPE_WIFI:
                if (barcode.getWifi() != null) {
                    return String.format("SSID: %s\nPassword: %s\nSecurity: %s",
                            barcode.getWifi().getSsid(),
                            barcode.getWifi().getPassword(),
                            getWifiSecurityType(barcode.getWifi().getEncryptionType()));
                }
                break;
                
            case Barcode.TYPE_GEO:
                if (barcode.getGeoPoint() != null) {
                    return String.format("Latitude: %f\nLongitude: %f",
                            barcode.getGeoPoint().getLat(),
                            barcode.getGeoPoint().getLng());
                }
                break;
                
            case Barcode.TYPE_CALENDAR_EVENT:
                if (barcode.getCalendarEvent() != null) {
                    Barcode.CalendarEvent event = barcode.getCalendarEvent();
                    StringBuilder eventText = new StringBuilder();
                    if (event.getSummary() != null) {
                        eventText.append("Event: ").append(event.getSummary()).append("\n");
                    }
                    if (event.getDescription() != null) {
                        eventText.append("Description: ").append(event.getDescription()).append("\n");
                    }
                    if (event.getLocation() != null) {
                        eventText.append("Location: ").append(event.getLocation()).append("\n");
                    }
                    if (event.getStart() != null) {
                        eventText.append("Start: ").append(event.getStart().toString()).append("\n");
                    }
                    if (event.getEnd() != null) {
                        eventText.append("End: ").append(event.getEnd().toString());
                    }
                    return eventText.toString().trim();
                }
                break;
                
            case Barcode.TYPE_DRIVER_LICENSE:
                if (barcode.getDriverLicense() != null) {
                    Barcode.DriverLicense license = barcode.getDriverLicense();
                    StringBuilder licenseText = new StringBuilder();
                    
                    if (license.getDocumentType() != null) {
                        licenseText.append("Type: ").append(license.getDocumentType()).append("\n");
                    }
                    if (license.getFirstName() != null) {
                        licenseText.append("First: ").append(license.getFirstName()).append("\n");
                    }
                    if (license.getMiddleName() != null) {
                        licenseText.append("Middle: ").append(license.getMiddleName()).append("\n");
                    }
                    if (license.getLastName() != null) {
                        licenseText.append("Last: ").append(license.getLastName()).append("\n");
                    }
                    if (license.getGender() != null) {
                        licenseText.append("Gender: ").append(license.getGender()).append("\n");
                    }
                    if (license.getAddressCity() != null) {
                        licenseText.append("City: ").append(license.getAddressCity()).append("\n");
                    }
                    if (license.getAddressState() != null) {
                        licenseText.append("State: ").append(license.getAddressState()).append("\n");
                    }
                    if (license.getAddressStreet() != null) {
                        licenseText.append("Street: ").append(license.getAddressStreet()).append("\n");
                    }
                    if (license.getAddressZip() != null) {
                        licenseText.append("ZIP: ").append(license.getAddressZip()).append("\n");
                    }
                    if (license.getBirthDate() != null) {
                        licenseText.append("DOB: ").append(license.getBirthDate()).append("\n");
                    }
                    if (license.getIssueDate() != null) {
                        licenseText.append("Issued: ").append(license.getIssueDate()).append("\n");
                    }
                    if (license.getExpiryDate() != null) {
                        licenseText.append("Expires: ").append(license.getExpiryDate()).append("\n");
                    }
                    if (license.getIssuingCountry() != null) {
                        licenseText.append("Country: ").append(license.getIssuingCountry()).append("\n");
                    }
                    if (license.getLicenseNumber() != null) {
                        licenseText.append("License #: ").append(license.getLicenseNumber());
                    }
                    
                    return licenseText.toString().trim();
                }
                break;
        }
        
        // Default: return raw value
        return rawValue;
    }
    
    // Helper method to get phone type as string
    private static String getPhoneTypeString(int type) {
        switch (type) {
            case Barcode.Phone.TYPE_FAX: return "Fax";
            case Barcode.Phone.TYPE_HOME: return "Home";
            case Barcode.Phone.TYPE_MOBILE: return "Mobile";
            case Barcode.Phone.TYPE_WORK: return "Work";
            default: return "Other";
        }
    }
    
    // Helper method to get email type as string
    private static String getEmailTypeString(int type) {
        switch (type) {
            case Barcode.Email.TYPE_HOME: return "Home";
            case Barcode.Email.TYPE_WORK: return "Work";
            default: return "Other";
        }
    }
    
    // Helper method to get WiFi security type as string
    private static String getWifiSecurityType(int type) {
        switch (type) {
            case Barcode.WiFi.TYPE_OPEN: return "Open";
            case Barcode.WiFi.TYPE_WEP: return "WEP";
            case Barcode.WiFi.TYPE_WPA: return "WPA";
            default: return "Unknown";
        }
    }
}
