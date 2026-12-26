package data;

import java.sql.Timestamp;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.sql.ResultSet;
import java.util.Map;
import data.LocalResultSet;

public class ResultSetImpl implements LocalResultSet {

    private Map<String, Object>[] data;
    private Object[][] values;
    private int indexData;

    @SuppressWarnings("unchecked")
    public ResultSetImpl(final ResultSet rs) throws Exception {
        this.indexData = -1;
        try {
            final ResultSetMetaData rsmd = rs.getMetaData();
            final int nColumn = rsmd.getColumnCount();
            final List<Map<String, Object>> rowMaps = new ArrayList<>();
            final List<Object[]> rowValues = new ArrayList<>();
            while (rs.next()) {
                final Map<String, Object> rowMap = new HashMap<>();
                final Object[] rowArr = new Object[nColumn];
                for (int j = 1; j <= nColumn; ++j) {
                    final String tableName = rsmd.getTableName(j);
                    final String columnLabel = rsmd.getColumnLabel(j);
                    final String columnName = (columnLabel != null && !columnLabel.isBlank()) ? columnLabel : rsmd.getColumnName(j);
                    final Object columnValue = rs.getObject(j);
                    if (columnName != null) {
                        final String colLower = columnName.toLowerCase();
                        rowMap.put(colLower, columnValue);
                        rowMap.put((tableName != null ? tableName.toLowerCase() : "") + "." + colLower, columnValue);
                    }
                    rowArr[j - 1] = columnValue;
                }
                rowMaps.add(rowMap);
                rowValues.add(rowArr);
            }
            this.data = rowMaps.toArray(new HashMap[0]);
            this.values = rowValues.toArray(new Object[0][]);
        } catch (final Exception e) {
            throw e;
        } finally {
            if (rs != null) {
                java.sql.Statement stmt = null;
                try {
                    stmt = rs.getStatement();
                } catch (final Exception ex) {
                }
                try {
                    rs.close();
                } catch (final Exception ex) {
                }
                if (stmt != null) {
                    try {
                        stmt.close();
                    } catch (final Exception ex) {
                    }
                }
            }
        }
    }

    @Override
    public void dispose() {
        if (this.data != null) {
            for (Map<String, Object> map : this.data) {
                if (map != null) {
                    map.clear();
                }
            }
            this.data = null;
        }
        if (this.values != null) {
            for (int i = 0; i < this.values.length; i++) {
                Object[] array = this.values[i];
                if (array != null) {
                    for (int j = 0; j < array.length; j++) {
                        array[j] = null;
                    }
                    this.values[i] = null;
                }
            }
            this.values = null;
        }
        this.indexData = -1;
    }

    @Override
    public boolean next() throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        ++this.indexData;
        return this.indexData < this.data.length;
    }

    @Override
    public boolean first() throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.data.length == 0) {
            this.indexData = -1;
            return false;
        }
        this.indexData = 0;
        return true;
    }

    @Override
    public boolean gotoResult(final int index) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (index < 0 || index >= this.data.length) {
            throw new Exception("Index out of bound");
        }
        this.indexData = index;
        return true;
    }

    @Override
    public boolean gotoFirst() throws Exception {
        if (this.data == null || this.data.length == 0) {
            throw new Exception("No data available");
        }
        this.indexData = 0;
        return true;
    }

    @Override
    public void gotoBeforeFirst() {
        this.indexData = -1;
    }

    @Override
    public boolean gotoLast() throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.data.length == 0) {
            this.indexData = -1;
            return false;
        }
        this.indexData = this.data.length - 1;
        return true;
    }

    @Override
    public int getRows() throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        return this.data.length;
    }

    private Number asNumber(final Object obj) {
        if (obj == null) {
            return 0;
        }
        if (obj instanceof Number n) {
            return n;
        }
        if (obj instanceof Boolean b) {
            return b ? 1 : 0;
        }
        return Double.parseDouble(String.valueOf(obj));
    }

    private boolean asBoolean(final Object obj) {
        if (obj == null) {
            return false;
        }
        if (obj instanceof Boolean b) {
            return b;
        }
        if (obj instanceof Number n) {
            return n.intValue() == 1;
        }
        return Boolean.parseBoolean(String.valueOf(obj));
    }

    @Override
    public byte getByte(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.values[this.indexData][column - 1]).byteValue();
    }

    @Override
    public byte getByte(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.data[this.indexData].get(column.toLowerCase())).byteValue();
    }

    @Override
    public int getInt(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.values[this.indexData][column - 1]).intValue();
    }

    @Override
    public int getInt(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.data[this.indexData].get(column.toLowerCase())).intValue();
    }

    @Override
    public float getFloat(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.values[this.indexData][column - 1]).floatValue();
    }

    @Override
    public float getFloat(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.data[this.indexData].get(column.toLowerCase())).floatValue();
    }

    @Override
    public double getDouble(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.values[this.indexData][column - 1]).doubleValue();
    }

    @Override
    public double getDouble(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.data[this.indexData].get(column.toLowerCase())).doubleValue();
    }

    @Override
    public long getLong(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.values[this.indexData][column - 1]).longValue();
    }

    @Override
    public long getLong(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.data[this.indexData].get(column.toLowerCase())).longValue();
    }

    @Override
    public String getString(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        final Object val = this.values[this.indexData][column - 1];
        return val == null ? null : String.valueOf(val);
    }

    @Override
    public String getString(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        final Object val = this.data[this.indexData].get(column.toLowerCase());
        return val == null ? null : String.valueOf(val);
    }

    @Override
    public Object getObject(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return this.values[this.indexData][column - 1];
    }

    @Override
    public Object getObject(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return this.data[this.indexData].get(column.toLowerCase());
    }

    @Override
    public boolean getBoolean(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asBoolean(this.values[this.indexData][column - 1]);
    }

    @Override
    public boolean getBoolean(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asBoolean(this.data[this.indexData].get(column.toLowerCase()));
    }

    @Override
    public Timestamp getTimestamp(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return (Timestamp) this.values[this.indexData][column - 1];
    }

    @Override
    public Timestamp getTimestamp(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return (Timestamp) this.data[this.indexData].get(column.toLowerCase());
    }

    @Override
    public short getShort(final int column) throws Exception {
        if (this.values == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.values[this.indexData][column - 1]).shortValue();
    }

    @Override
    public short getShort(final String column) throws Exception {
        if (this.data == null) {
            throw new Exception("No data available");
        }
        if (this.indexData == -1) {
            throw new Exception("Results need to be prepared in advance");
        }
        return asNumber(this.data[this.indexData].get(column.toLowerCase())).shortValue();
    }

    @Override
    public void close() {
        dispose();
    }

}
