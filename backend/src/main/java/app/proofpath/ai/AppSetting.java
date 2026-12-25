package app.proofpath.ai;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_setting")
class AppSetting {

    @Id
    private String key;

    private String value;

    protected AppSetting() {
    }

    void change(String value) {
        this.value = value;
    }

    String value() {
        return value;
    }
}
