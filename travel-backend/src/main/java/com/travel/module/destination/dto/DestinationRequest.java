package com.travel.module.destination.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.AssertTrue;
import java.math.BigDecimal;
import java.util.List;

@Data
public class DestinationRequest {

    @NotBlank(message = "目的地名称不能为空")
    private String name;

    @NotBlank(message = "地区不能为空")
    private String region;

    @NotBlank(message = "国家不能为空")
    private String country;

    @Pattern(regexp = "visited|wishlist", message = "请选择目的地状态")
    private String status;

    @NotBlank(message = "描述不能为空")
    private String description;

    private List<String> highlights;

    private String bestSeason;

    private List<ImageItem> images;

    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    @AssertTrue(message = "经度与纬度需要同时填写")
    public boolean isCoordinatePairValid() {
        return (latitude == null) == (longitude == null);
    }

    @DecimalMin("0") @DecimalMax("5")
    private BigDecimal rating;

    private List<String> tags;

    @NotNull(message = "归属者不能为空")
    @Pattern(regexp = "male|female|both", message = "请选择旅行者")
    private String owner;

    @Data
    public static class ImageItem {
        private String id;
        private String url;
        private String alt;
        private Integer width;
        private Integer height;
    }
}
