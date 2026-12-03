package com.Aniverse.Common.exception;

import java.util.Map;

public enum ErrorCode {
	///유저 서비스 에러코드 범위(E0010~)
	INVALID_ID_OR_PASSWORD(400,"E0010", "아이디 또는 비밀번호가 일치하지 않습니다."),
	EXIST_NOT_ID(400,"E0011", "아이디가 존재하지 않습니다."),
	Duple_Id(400,"E0020", "아이디가 존재합니다." ),
	Duple_nickname(400,"E0021", "닉네임ㅣ 존재합니다."),
	Duple_email(400,"E0022", "이메일이 존재합니다."),
	SAME_PASSWORD(409, "E0023", "이전 비번과 동일"),
	
	INTERNAL_SERVER_ERROR(500,"E9999", "서버 내부 오류가 발생했습니다."),//500에러 
	
	//인증 서비스 에러(E0030~)
	FAIL_SEND_MAIL(400,"E0030", "이메일이 전송 실패."),
	ISNOT_INFO(400,"E0031", "정보가 옳바르지 않습니다"),
	EXPIRED_CODE(400,"E0032" , "인증번호 만료"),
	INVALID_CODE(400,"E0033", "인증번호 불일치"),
	
	//카카오 로그인
	USER_NOT_INFO(400,"E0034", "아이디로 회원정보를 찾을 수없다."),
	IS_NOT_CODE(401,"E0035", "인증코드를 확인 할 수없습니다."),
	KAKAO_NEED_LINK(409, "E0040", "동일한 메일이 존재합니다."),
	
	//네이버 로그인
	NAVER_NEED_LINK(409, "E0041", "동일한 메일이 존재합니다."),
	
    // 공통/요청값 관련(추가 추천)
    MISSING_USER_HEADER(400, "E0100", "X-User-Id 헤더가 없습니다."),
    INVALID_UUID(400, "E0101", "UUID 형식이 올바르지 않습니다."),
    INVALID_PARAMETER(400, "E0102", "요청값이 올바르지 않습니다."),
    INVALID_FILE_TYPE(400, "E0103", "이미지 파일만 업로드할 수 있습니다."),
    PET_NOT_FOUND(404, "E0104", "반려동물 정보를 찾을 수 없습니다."),
    HOSPITAL_NOT_FOUND(404, "E0105", "병원 정보를 찾을 수 없습니다."),
    HOSPITAL_RESERVATION_UNAVAILABLE(409, "E0106", "현재 이 병원에는 예약 신청을 할 수 없습니다."),
    HOSPITAL_RESERVATION_CONFLICT(409, "E0107", "같은 병원과 시간에 신청 중이거나 확정된 예약이 있습니다."),
    RESERVATION_NOT_FOUND(404, "E0108", "예약 정보를 찾을 수 없습니다."),
    RESERVATION_CHANGED(409, "E0109", "예약 상태 또는 정보가 변경되어 수정할 수 없습니다. 다시 조회해주세요.");
	
	private final int status;
    private final String code;
    private final String message;


    ErrorCode(int status ,String code, String message) {
    	this.status = status;
        this.code = code;
        this.message = message;
    }
    public int getStatus() { return status; }
    public String getCode() { return code; }
    public String getMessage() { return message; }

}
