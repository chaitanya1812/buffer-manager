package com.buffermanager;

public interface RowFactory {
    public static String MOVIES_TABLE_NAME = "movies";
    public static String PEOPLE_TABLE_NAME = "people";
    public static String WORKEDON_TABLE_NAME = "workedon";

    CommonRow createFromData(byte[] data, int rowId);

    static RowFactory getRfFromTableName(String tableName){
        tableName  = tableName.toLowerCase();
        switch (tableName) {
            case MOVIES_TABLE_NAME:
                return new RowFactoryMovie();
            case PEOPLE_TABLE_NAME:
                return new RowFactoryPeople();
            case WORKEDON_TABLE_NAME:
                return new RowFactoryWorkedOn();
            default:
            return new RowFactoryJoinedRow();
        }
    }

    static RowFactory getRfFromFileName(String fileName){
        String fileNameStr  = fileName.toLowerCase();
        if (fileNameStr.contains(MOVIES_TABLE_NAME)){
            return new RowFactoryMovie();
        } else if (fileNameStr.contains(PEOPLE_TABLE_NAME)){
            return new RowFactoryPeople();
        } else if (fileNameStr.contains(WORKEDON_TABLE_NAME)){
            return new RowFactoryWorkedOn();
        }
        return new RowFactoryJoinedRow();
    }

    static String GetMoviesTableName(){return MOVIES_TABLE_NAME;}

    static RowFactory getMovieRowFactory(){return new RowFactoryMovie();}

    static RowFactory getWorkedOnRowFactory(){return new RowFactoryWorkedOn();}
    static RowFactory getPeopleRowFactory(){return new RowFactoryPeople();}

    static RowFactory getJoinedRowFactory(){return new RowFactoryJoinedRow();}

}



