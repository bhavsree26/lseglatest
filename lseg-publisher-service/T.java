import com.refinitiv.ema.access.*;
import com.refinitiv.ema.rdm.EmaRdm;
public class T {
  public static void main(String[] a) {
    FieldList fl = EmaFactory.createFieldList();
    fl.add(EmaFactory.createFieldEntry().uintValue(237, 2));
    RefreshMsg r = EmaFactory.createRefreshMsg().name("X").domainType(EmaRdm.MMT_MARKET_PRICE).state(OmmState.StreamState.OPEN, OmmState.DataState.OK, OmmState.StatusCode.NONE, "s").payload(fl).complete(true);
    System.out.println("name="+r.name());
    System.out.println("dtype="+r.payload().dataType());
    System.out.println("FIELD_LIST="+com.refinitiv.ema.access.DataType.DataTypes.FIELD_LIST);
  }
}
