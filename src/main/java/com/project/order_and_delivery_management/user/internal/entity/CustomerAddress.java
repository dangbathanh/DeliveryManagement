package com.project.order_and_delivery_management.user.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import java.math.BigDecimal;

@Entity
@Table(name = "customer_addresses")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE customer_addresses SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class CustomerAddress extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    Customer customer;

    @Column(name = "contact_name")
    String contactName;

    @Column(name = "contact_phone", nullable = false, length = 20)
    String contactPhone;

    @Column(name = "detail_address", nullable = false)
    String detailAddress;

    @Column(name = "map_address", nullable = false, columnDefinition = "TEXT")
    String mapAddress;

    @Column(
            name = "province_code",
            nullable = false,
            length = BaseConstant.PROVINCE_CODE_LENGTH
    )
    String provinceCode;

    @Column(nullable = false, precision = 10, scale = 8)
    BigDecimal latitude;

    @Column(nullable = false, precision = 11, scale = 8)
    BigDecimal longitude;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    boolean isDefault = false;

    public void updateDetails(
            String contactName,
            String contactPhone,
            String detailAddress,
            String mapAddress,
            String provinceCode,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        this.contactName = contactName;
        this.contactPhone = contactPhone;
        this.detailAddress = detailAddress;
        this.mapAddress = mapAddress;
        this.provinceCode = provinceCode;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void markDefault() {
        this.isDefault = true;
    }

    public void unmarkDefault() {
        this.isDefault = false;
    }

}
