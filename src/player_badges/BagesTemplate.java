package player_badges;

import item.Item;
import player.Player;
import server.Manager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 *
 * @author By beardev
 *
 */
public class BagesTemplate {

    public int id;
    public int idEffect;
    public int idItem;
    public String NAME;
    public List<Item.ItemOption> options = new ArrayList<>();

    public static int findIdItemByIdIdEffect(int idEffect) {
        for (BagesTemplate data : Manager.BAGES_TEMPLATES) {
            if (data.idEffect == idEffect) {
                return data.idItem;
            }
        }
        return -1;
    }

    public static int fineIdEffectbyIdItem(int idItem) {
        for (BagesTemplate data : Manager.BAGES_TEMPLATES) {
            if (data.idItem == idItem) {
                return data.idEffect;
            }
        }
        return -1;
    }

    public static BagesTemplate fineBadgesbyIdItem(int idItem) {
        for (BagesTemplate data : Manager.BAGES_TEMPLATES) {
            if (data.idItem == idItem) {
                return data;
            }
        }
        return null;
    }

    public static List<Integer> listEffect(Player player) {
        Set<Integer> setIdItem = new HashSet<>();
        if (player == null || player.dataBadges == null || Manager.BAGES_TEMPLATES == null) {
            return new ArrayList<>(setIdItem);
        }
        synchronized (player.dataBadges) {
            for (BadgesData data : player.dataBadges) {
                if (data == null) {
                    continue;
                }
                for (BagesTemplate temp : Manager.BAGES_TEMPLATES) {
                    if (temp != null && temp.idEffect == data.idBadGes) {
                        setIdItem.add(temp.idItem);
                    }
                }
            }
        }
        return new ArrayList<>(setIdItem);
    }

    public static List<Item.ItemOption> sendListItemOption(Player player) {
        List<Item.ItemOption> listOptions = new ArrayList<>();
        if (player == null || player.dataBadges == null || Manager.BAGES_TEMPLATES == null) {
            return listOptions;
        }
        synchronized (player.dataBadges) {
            for (BadgesData data : player.dataBadges) {
                if (data == null || !data.isUse) {
                    continue;
                }
                for (BagesTemplate temp : Manager.BAGES_TEMPLATES) {
                    if (temp != null && data.idBadGes == temp.idEffect && temp.options != null) {
                        for (Item.ItemOption opt : temp.options) {
                            if (opt != null) {
                                listOptions.add(new Item.ItemOption(opt));
                            }
                        }
                    }
                }
            }
        }
        return listOptions;
    }

}
