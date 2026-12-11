package com.ptit.example.client;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class ServiceAvailabilityAdvice {
    @ExceptionHandler(HttpClientErrorException.class)
    public ModelAndView handleClientFailure(HttpClientErrorException exception) {
        ModelAndView view = new ModelAndView("request-error");
        HttpStatusCode status = exception.getStatusCode();
        view.setStatus(status);
        view.addObject("message", switch (status.value()) {
            case 400 -> "Thông tin gửi lên chưa hợp lệ. Hãy kiểm tra lại đơn hàng.";
            case 404 -> "Không tìm thấy đơn hoặc món được yêu cầu.";
            case 409 -> "Trạng thái hiện tại không cho phép thực hiện thao tác này.";
            case 422 -> "Món đã chọn không còn phục vụ.";
            default -> "Dịch vụ không thể thực hiện yêu cầu này.";
        });
        return view;
    }

    @ExceptionHandler(RestClientException.class)
    public ModelAndView handleServiceFailure(RestClientException exception) {
        ModelAndView view = new ModelAndView("service-unavailable");
        view.setStatus(HttpStatus.SERVICE_UNAVAILABLE);
        view.addObject("message", "Một dịch vụ nhà hàng chưa phản hồi. Hãy thử lại sau.");
        return view;
    }
}
