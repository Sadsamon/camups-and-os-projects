package edu.example.campus.dto;

/** Public response data, independent of JPA entities. */
public class ErrorDto {
    private String code;
    private String message;

    public ErrorDto() { }
    public ErrorDto(String code, String message) {
        this.code = code;
        this.message = message;
    }
    public String getCode() { return code; }
    public void setCode(String value) { this.code = value; }
    public String getMessage() { return message; }
    public void setMessage(String value) { this.message = value; }
}
