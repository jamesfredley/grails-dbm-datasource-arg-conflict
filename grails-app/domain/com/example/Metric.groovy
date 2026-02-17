package com.example

import grails.gorm.annotation.Entity

@Entity
class Metric {
    String name
    Double value

    static mapping = {
        datasource 'secondary'
    }
}
