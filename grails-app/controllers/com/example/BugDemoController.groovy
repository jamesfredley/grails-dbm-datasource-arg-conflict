package com.example

import grails.converters.JSON
import groovy.transform.CompileStatic

@CompileStatic
class BugDemoController {

    def index() {
        Map result = [
            bug_present  : true,
            description  : 'Gradle dbm* tasks with --dataSource parameter fail because Spring Boot intercepts the argument as a property override',
            reproduce    : './gradlew dbmStatus -Pargs="--dataSource=secondary"',
            workaround   : './grailsw dbm-status --dataSource=secondary',
            details      : 'GrailsApplicationContextCommandRunner.run() passes ALL args to SpringApplication.run(), which interprets --dataSource=secondary as a property override, corrupting GORM datasource configuration'
        ] as Map
        render result as JSON
    }
}
