# Gravatar Plugin

[![Build Status](https://ci.jenkins.io/buildStatus/icon?job=Plugins%2Fgravatar-plugin%2Fmain)](https://ci.jenkins.io/job/Plugins/job/gravatar-plugin/job/main)
[![Coverage](https://ci.jenkins.io/buildStatus/icon?job=Plugins%2Fgravatar-plugin%2Fmain&subject=coverage&status=%24%7BinstructionCoverage%7D&color=%24%7BcolorInstructionCoverage%7D)](https://ci.jenkins.io/job/Plugins/job/gravatar-plugin/job/main/coverage)
[![Jenkins Plugin](https://img.shields.io/jenkins/plugin/v/gravatar)](https://plugins.jenkins.io/gravatar)
[![Changelog](https://img.shields.io/github/v/tag/jenkinsci/gravatar-plugin?label=changelog)](https://github.com/jenkinsci/gravatar-plugin/releases/latest)
[![Jenkins Plugin Installs](https://img.shields.io/jenkins/plugin/i/gravatar?color=blue)](https://plugins.jenkins.io/gravatar)
[![GitHub contributors](https://img.shields.io/github/contributors/jenkinsci/gravatar-plugin?color=blue)](https://github.com/jenkinsci/gravatar-plugin/graphs/contributors)

This plugins shows [Gravatar](http://gravatar.com/) avatars instead of
the generic user image.

![](docs/images/users.png)

![](docs/images/gravatar.png)

Also on the search pallet

![](docs/images/search.png)

## Usage

After installation, the plugin will automatically show Gravatars for the users who have an email and a Gravatar. No extra configuration needed except installing the plugin.

### Images from another server

To show images from another avatar server instead of Gravatar, go to **Manage Jenkins** → **System** and set
**Avatar URL template** in the **Gravatar** section to the URL of a user's image. These placeholders are filled in for each user:

| Placeholder | Value |
|---|---|
| `{email}` | the email address of the user |
| `{md5}` | the MD5 hash of the trimmed, lower-case email address, as Gravatar uses it |
| `{userid}` | the Jenkins user ID |
| `{size}` | the image size in pixels |

For example, `https://avatars.example.com/avatar/{md5}?s={size}`.

As with Gravatar, only users with an email address get an image, and the plugin checks that the image exists with a `HEAD` request.
If the server does not answer with 200 or 304, Jenkins shows its default image for that user.

## Caveats

The plugin will re-check every 30 minutes to see if any user has
configured a Gravatar. Therefore, if you have configured a Gravatar and it does
not show up, please wait at least 30 minutes before thinking it is a bug.
