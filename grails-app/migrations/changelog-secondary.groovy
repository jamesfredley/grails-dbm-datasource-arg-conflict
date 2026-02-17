databaseChangeLog = {
    changeSet(author: "demo", id: "001-metric-table") {
        createTable(tableName: "metric") {
            column(autoIncrement: true, name: "id", type: "BIGINT") {
                constraints(nullable: false, primaryKey: true)
            }
            column(name: "version", type: "BIGINT") {
                constraints(nullable: false)
            }
            column(name: "name", type: "VARCHAR(255)") {
                constraints(nullable: false)
            }
            column(name: "value", type: "DOUBLE") {
                constraints(nullable: false)
            }
        }
    }
}
