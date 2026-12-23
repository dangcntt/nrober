package database;


import com.google.gson.Gson;
import com.google.gson.JsonObject;
import data.LocalManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLSyntaxErrorException;
import lombok.Getter;
import lombok.Setter;
import utils.Logger;

public class EventDAO {

    private static boolean eventTableMissing = false;

    @Setter
    @Getter
    private static long remainingTimeToIncreasePotentialAndPower = 0;
    @Setter
    @Getter
    private static long remainingTimeToIncreaseHP = 0;
    @Setter
    @Getter
    private static long remainingTimeToIncreaseMP = 0;
    @Setter
    @Getter
    private static long remainingTimeToIncreaseDame = 0;

    public static void loadInternationalWomensDayEvent() {
        if (eventTableMissing) {
            return;
        }
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement("SELECT `data` FROM `event` WHERE `name` = 'international_womens_day'");
                ResultSet rs = ps.executeQuery()) {
            if (rs.first()) {
                Gson gson = new Gson();
                JsonObject jsonObject = gson.fromJson(String.valueOf(rs.getString("data")), JsonObject.class);
                if (jsonObject != null) {
                    if (jsonObject.has("damePrecent")) {
                        remainingTimeToIncreaseDame = jsonObject.getAsJsonPrimitive("damePrecent").getAsLong();
                    }
                    if (jsonObject.has("hpPrecent")) {
                        remainingTimeToIncreaseHP = jsonObject.getAsJsonPrimitive("hpPrecent").getAsLong();
                    }
                    if (jsonObject.has("mpPrecent")) {
                        remainingTimeToIncreaseMP = jsonObject.getAsJsonPrimitive("mpPrecent").getAsLong();
                    }
                    if (jsonObject.has("papPrecent")) {
                        remainingTimeToIncreasePotentialAndPower = jsonObject.getAsJsonPrimitive("papPrecent").getAsLong();
                    }
                }
            }
        } catch (SQLSyntaxErrorException ex) {
            eventTableMissing = true;
            Logger.warningln("[EventDAO] Bảng `event` không tồn tại, bỏ qua tải dữ liệu sự kiện.");
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1146 || (ex.getMessage() != null && ex.getMessage().contains("doesn't exist"))) {
                eventTableMissing = true;
                Logger.warningln("[EventDAO] Bảng `event` không tồn tại, bỏ qua tải dữ liệu sự kiện.");
            } else {
                Logger.warningln("[EventDAO] Không thể tải dữ liệu sự kiện: " + ex.getMessage());
            }
        } catch (Exception ex) {
            Logger.warningln("[EventDAO] Lỗi tải dữ liệu sự kiện: " + ex.getMessage());
        }
    }

    public static void save() {
        if (eventTableMissing) {
            return;
        }
        try {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("damePrecent", remainingTimeToIncreaseDame);
            jsonObject.addProperty("hpPrecent", remainingTimeToIncreaseHP);
            jsonObject.addProperty("mpPrecent", remainingTimeToIncreaseMP);
            jsonObject.addProperty("papPrecent", remainingTimeToIncreasePotentialAndPower);

            String jsonData = jsonObject.toString();

            LocalManager.executeUpdate("UPDATE `event` SET `data` = ? WHERE `name` = 'international_womens_day'", jsonData);
        } catch (Exception e) {
            if (e.getMessage() != null && (e.getMessage().contains("doesn't exist") || e.getMessage().contains("1146"))) {
                eventTableMissing = true;
                Logger.warningln("[EventDAO] Bảng `event` không tồn tại, bỏ qua lưu dữ liệu sự kiện.");
            } else {
                Logger.warningln("[EventDAO] Lỗi save Event Data: " + e.getMessage());
            }
        }

    }

}
